# Monitoring Service (OpsHub)

Microservice responsible for scheduled health polling, latency recording, statistics computation, and real-time dashboard visualization.

- **Port**: `8083`
- **Database**: `monitoringdb` (MySQL in production / H2 in-memory in dev & test)
- **Scheduled Poller**: `@Scheduled(fixedRate = 30000)` polling `/health` on User Service and Task Service
- **Real-Time UI**: Live dashboard with Chart.js visualization at `http://localhost:8083/dashboard`

## REST & Web Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/metrics/{serviceName}` | Recent health check entries (e.g. `/metrics/user-service?limit=50`) |
| `GET` | `/metrics/{serviceName}/summary` | Summary stats: average latency, min/max, uptime %, error count |
| `GET` | `/metrics` | All recent health events across all services |
| `GET` | `/metrics/summary` | Combined metrics summary for all services |
| `GET` | `/dashboard` | Interactive Chart.js web dashboard |
| `GET` | `/health` | Health status for Monitoring Service itself |

## Running Locally

```bash
# Build
mvn clean package -pl monitoring-service

# Run with default H2 in-memory DB
java -jar monitoring-service/target/monitoring-service-1.0.0.jar

# Run with MySQL profile
java -Dspring.profiles.active=mysql -jar monitoring-service/target/monitoring-service-1.0.0.jar
```
