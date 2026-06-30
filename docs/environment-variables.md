# Sentinel Environment Variables

This document catalogs all the environment variables required to run Sentinel across all environments (local, staging, production).

## Backend Core
| Variable | Purpose | Where to get value | Required? |
| :--- | :--- | :--- | :--- |
| `SENTINEL_ENV` | Toggles environment-specific features (e.g., structured JSON logging). | Set to `production` or `development`. | Optional (Defaults to `development`) |
| `FRONTEND_URL` | Used for CORS mapping to allow the Next.js frontend to access the API. | URL of the deployed frontend (e.g., `https://sentinel.vercel.app`). | Required |

## Database (MongoDB)
| Variable | Purpose | Where to get value | Required? |
| :--- | :--- | :--- | :--- |
| `MONGO_URI` | The connection string to the MongoDB cluster. | Provided by MongoDB Atlas or your local Docker host. | Required |

## Event Bus (Redis)
| Variable | Purpose | Where to get value | Required? |
| :--- | :--- | :--- | :--- |
| `REDIS_HOST` | Hostname for the Redis instance running the `sentinel:events` stream. | Provided by Azure Cache for Redis, AWS ElastiCache, or local Docker. | Required |
| `REDIS_PORT` | Port for the Redis instance. | Usually `6379`. | Required |

## Security & Authentication
| Variable | Purpose | Where to get value | Required? |
| :--- | :--- | :--- | :--- |
| `JWT_SECRET` | Used to sign and verify JSON Web Tokens across the Backend and CLI. | Generate a secure, randomized 256-bit string. | Required |
| `GITHUB_CLIENT_ID` | OAuth Client ID for authenticating users via GitHub. | Create an OAuth App in GitHub Developer Settings. | Required |
| `GITHUB_CLIENT_SECRET` | OAuth Client Secret for authenticating users. | Generate in the GitHub OAuth App settings. | Required |

## Integrations
| Variable | Purpose | Where to get value | Required? |
| :--- | :--- | :--- | :--- |
| `SLACK_WEBHOOK_URL` | Destination webhook to post `CRITICAL` alerts. | Create an Incoming Webhook in your Slack Workspace settings. | Optional |

## Observability
| Variable | Purpose | Where to get value | Required? |
| :--- | :--- | :--- | :--- |
| `OTEL_EXPORTER_OTLP_ENDPOINT` | The endpoint where OpenTelemetry spans are exported. | Provided by Jaeger, Honeycomb, or local OTLP collector. | Optional (Defaults to `http://localhost:4317`) |
| `APPINSIGHTS_INSTRUMENTATIONKEY` | Key for Azure Application Insights metrics. | Auto-provisioned by Azure ARM/Bicep template. | Optional |
| `APPLICATIONINSIGHTS_CONNECTION_STRING` | Full connection string for Azure Application Insights. | Auto-provisioned by Azure ARM/Bicep template. | Optional |

## Deployment / CI/CD (GitHub Secrets)
*These variables are securely injected into GitHub Actions, not necessarily the runtime app.*

| Variable | Purpose | Where to get value | Required? |
| :--- | :--- | :--- | :--- |
| `ACR_LOGIN_SERVER` | Azure Container Registry URL. | Azure Portal (ACR Access Keys). | Required (CD) |
| `ACR_USERNAME` | ACR Admin Username. | Azure Portal (ACR Access Keys). | Required (CD) |
| `ACR_PASSWORD` | ACR Admin Password. | Azure Portal (ACR Access Keys). | Required (CD) |
| `AZURE_CREDENTIALS` | JSON string defining Service Principal permissions. | Generated via `az ad sp create-for-rbac`. | Required (CD) |
| `AZURE_WEBAPP_NAME` | The name of the Azure App Service. | Matches the `webAppName` deployed via Bicep. | Required (CD) |
| `VERCEL_TOKEN` | Token for deploying the Next.js frontend via Vercel CLI. | Generated in Vercel Account Settings. | Required (CD) |
