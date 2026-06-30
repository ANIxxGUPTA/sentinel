# Sentinel 🛡️

## What is Sentinel
Sentinel is an enterprise-grade DORA metrics ingestion and analytics engine. It securely processes webhook events from source control repositories to compute crucial engineering velocity and stability metrics in real-time. By utilizing a decoupled event-driven architecture, Sentinel exposes these metrics via a secure API for interactive dashboards and automated CI/CD gating.

## Architecture

```
[ GitHub Webhooks ] ---> ( 1. Ingestion Layer - Javalin API )
                                 |
                                 v
                        ( 2. Message Broker - Redis Stream )
                                 |
                                 v
[ MongoDB Storage ] <--- ( 3. Processing Engine - Workers ) ---> [ Slack Alerts ]
                                 |
                                 v
                        ( 4. API & Analytics Layer - GraphQL/REST )
                                 |
                                 v
                 ( 5. Presentation Layer - Next.js / Java CLI )
```

## Quick Start

Get the entire stack (API, Frontend, Database, Message Broker, Observability) running locally in under 5 minutes:

1. **Start Infrastructure Services:**
   ```bash
   docker compose up -d redis mongodb prometheus grafana
   ```
2. **Build and Run the Backend API:**
   ```bash
   cd sentinel-backend
   cp .env.example .env # Modify if needed
   mvn clean package
   java -jar target/sentinel-backend-1.0-SNAPSHOT.jar
   ```
3. **Run the Next.js Dashboard:**
   ```bash
   cd sentinel-frontend
   npm ci
   npm run dev
   ```

## DORA Metrics Tracked

| Metric | Description | Value |
| :--- | :--- | :--- |
| **Deployment Frequency** | How often code is deployed to production. | Higher is better (Elite: Multiple times a day) |
| **Lead Time for Changes** | Time from commit to production deployment. | Lower is better (Elite: < 1 Hour) |
| **Change Failure Rate** | Percentage of deployments causing failures in production. | Lower is better (Elite: 0-15%) |
| **Time to Restore (MTTR)** | How long it takes to recover from a failure in production. | Lower is better (Elite: < 1 Hour) |

## Command Line Interface (CLI)

Sentinel ships with a powerful `picocli` CLI tool for querying metrics directly from your terminal or CI/CD pipelines.

```bash
cd sentinel-cli
mvn clean package
java -jar target/sentinel-cli-1.0-SNAPSHOT.jar status --repo sentinel-backend --window 7d
```

**Example Output:**
```
┌─────────────────────────┬──────────────────┬────────┐
│ Metric                  │ Value            │ Tier   │
├─────────────────────────┼──────────────────┼────────┤
│ Deployment Frequency    │ 4.5/day          │ ELITE  │
│ Lead Time for Changes   │ 45.2 mins        │ ELITE  │
│ Change Failure Rate     │ 12.5%            │ HIGH   │
│ MTTR                    │ 2.1 hours        │ HIGH   │
└─────────────────────────┴──────────────────┴────────┘
```

## Running Load Tests

Sentinel is rigorously performance-tested to ensure low latency under heavy webhook ingestion volume.
To run the included Locust load tests locally:

1. Install Locust: `pip install locust`
2. Start the backend server on `localhost:8080`.
3. Run the harness:
   ```bash
   cd sentinel-backend/load-tests
   locust -f locustfile.py --headless -u 100 -r 10 --run-time 5m --host http://localhost:8080
   ```

## Deploying to Azure

Sentinel utilizes native Bicep IaC templates for zero-downtime deployments to Azure App Services.

```bash
# Provision Infrastructure
az deployment group create --resource-group MyResourceGroup --template-file azure-deploy/azure-app-service.bicep

# Trigger CD Pipeline
git push origin main
```
See `.github/workflows/deploy.yml` for automated deployment mechanics.

## Contributing

1. Fork the repository.
2. Create your feature branch (`git checkout -b feature/amazing-feature`).
3. Commit your changes (`git commit -m 'Add amazing feature'`).
4. Ensure all tests pass (`mvn test` and `npm run type-check`).
5. Push to the branch (`git push origin feature/amazing-feature`).
6. Open a Pull Request.
