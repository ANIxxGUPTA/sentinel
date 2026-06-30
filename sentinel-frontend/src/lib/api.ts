export interface MetricResult {
  metricName: string;
  value: number;
  unit: string;
  repoName: string;
  calculatedAt: string;
  windowStart: string;
  windowEnd: string;
}

export interface DoraMetrics {
  deploymentFrequency: number;
  leadTime: number;
  changeFailureRate: number;
  mttr: number;
}

export interface Alert {
  alertId: string;
  repoName: string;
  ruleName: string;
  severity: 'INFO' | 'WARNING' | 'CRITICAL';
  message: string;
  triggeredAt: string;
  status: 'OPEN' | 'ACKNOWLEDGED' | 'RESOLVED';
}

const API_URL = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080/api';

async function fetchWithAuth(url: string, token: string, options: RequestInit = {}) {
  const headers = new Headers(options.headers || {});
  headers.set('Authorization', `Bearer ${token}`);
  
  const response = await fetch(`${API_URL}${url}`, {
    ...options,
    headers
  });
  
  if (!response.ok) {
    const errorData = await response.json().catch(() => ({}));
    throw new Error(errorData.error || `API Error: ${response.status}`);
  }
  
  return response.json();
}

export async function getDoraMetrics(repo: string, token: string): Promise<DoraMetrics> {
  return fetchWithAuth(`/metrics/${repo}/dora`, token);
}

export async function getMetrics(repo: string, window: string, token: string): Promise<MetricResult[]> {
  return fetchWithAuth(`/metrics/${repo}?window=${window}`, token);
}

export async function getAlerts(repo: string, token: string): Promise<Alert[]> {
  return fetchWithAuth(`/alerts/${repo}`, token);
}

export async function acknowledgeAlert(alertId: string, token: string): Promise<void> {
  await fetchWithAuth(`/alerts/${alertId}/acknowledge`, token, { method: 'POST' });
}
