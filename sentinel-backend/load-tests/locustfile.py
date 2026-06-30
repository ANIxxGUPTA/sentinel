import hmac
import hashlib
import json
import random
import time
import uuid
from locust import HttpUser, task, between, events
import jwt # PyJWT

# Seed the random list of repos
REPOS = [f"sentinel-repo-{i}" for i in range(1, 11)]

# Static JWT for tests based on a test secret
JWT_SECRET = "test_secret_for_load_tests_12345678901234567890123456789012"
TEST_JWT = jwt.encode(
    {
        "userId": "locust-user",
        "email": "locust@example.com",
        "repoAccess": REPOS,
        "iss": "sentinel",
        "exp": int(time.time()) + 3600
    },
    JWT_SECRET,
    algorithm="HS256"
)

class WebhookUser(HttpUser):
    weight = 70
    wait_time = between(0.1, 0.5)

    @task
    def send_webhook(self):
        repo_name = random.choice(REPOS)
        payload = {
            "repository": {
                "name": repo_name,
                "full_name": f"org/{repo_name}"
            },
            "ref": f"refs/heads/branch-{random.randint(1, 5)}",
            "commits": [{"id": str(uuid.uuid4()), "message": "Test commit"}]
        }
        
        payload_bytes = json.dumps(payload).encode('utf-8')
        signature = 'sha256=' + hmac.new(b"test_webhook_secret", payload_bytes, hashlib.sha256).hexdigest()
        
        headers = {
            "Content-Type": "application/json",
            "X-GitHub-Event": "push",
            "X-Hub-Signature-256": signature
        }
        
        self.client.post("/api/webhooks/github", data=payload_bytes, headers=headers, name="/api/webhooks/github")

class DashboardUser(HttpUser):
    weight = 25
    wait_time = between(1.0, 3.0)

    @task
    def view_dashboard(self):
        repo_name = random.choice(REPOS)
        headers = {"Authorization": f"Bearer {TEST_JWT}"}
        
        self.client.get(f"/api/metrics/{repo_name}/dora?window=LAST_7D", headers=headers, name="/api/metrics/{repo}/dora")
        self.client.get(f"/api/alerts/{repo_name}", headers=headers, name="/api/alerts/{repo}")

class AlertAcknowledgeUser(HttpUser):
    weight = 5
    wait_time = between(5.0, 10.0)

    @task
    def acknowledge_alert(self):
        alert_id = str(uuid.uuid4())
        headers = {"Authorization": f"Bearer {TEST_JWT}"}
        self.client.post(f"/api/alerts/{alert_id}/acknowledge", headers=headers, name="/api/alerts/{alert_id}/acknowledge")

# Custom Validator
class LoadTestValidator:
    def __init__(self):
        self.webhook_latencies = []
        self.errors = 0
        self.total_requests = 0

    def on_request(self, request_type, name, response_time, response_length, exception, context, **kwargs):
        self.total_requests += 1
        if exception or (kwargs.get('response') and kwargs['response'].status_code >= 400):
            self.errors += 1
            
        if name == "/api/webhooks/github":
            self.webhook_latencies.append(response_time)

validator = LoadTestValidator()

@events.request.add_listener
def on_request(**kwargs):
    validator.on_request(**kwargs)

@events.quitting.add_listener
def on_quitting(environment, **kwargs):
    latencies = sorted(validator.webhook_latencies)
    if not latencies:
        return
        
    p95_index = int(len(latencies) * 0.95)
    p99_index = int(len(latencies) * 0.99)
    
    p95 = latencies[p95_index]
    p99 = latencies[p99_index]
    error_rate = (validator.errors / validator.total_requests) * 100 if validator.total_requests > 0 else 0

    print("\n--- Load Test Assertions ---")
    
    # 1. P95 webhook latency < 50ms
    if p95 < 50:
        print(f"✅ P95 Webhook Latency: {p95:.2f}ms (< 50ms)")
    else:
        print(f"❌ P95 Webhook Latency: {p95:.2f}ms (>= 50ms)")
        environment.process_exit_code = 1

    # 2. P99 webhook latency < 200ms
    if p99 < 200:
        print(f"✅ P99 Webhook Latency: {p99:.2f}ms (< 200ms)")
    else:
        print(f"❌ P99 Webhook Latency: {p99:.2f}ms (>= 200ms)")
        environment.process_exit_code = 1

    # 3. Error rate < 0.5%
    if error_rate < 0.5:
        print(f"✅ Error Rate: {error_rate:.2f}% (< 0.5%)")
    else:
        print(f"❌ Error Rate: {error_rate:.2f}% (>= 0.5%)")
        environment.process_exit_code = 1

    print("----------------------------\n")
