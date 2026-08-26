# OpsHub Cross-Team Coordination Log & Engineering Notes

This document captures architectural alignment, contract agreements, and operational failure scenarios simulated during the development of OpsHub.

---

### [2026-08-10] Milestone 1: User Service Contract Agreement
**Participants**: User Service Team, Task Service Team  
**Topic**: Establishing ID verification contract for assigned tasks.
- **Agreement**: User Service exposes `GET /users/{id}` returning `200 OK` with user details or `404 Not Found` when the ID does not exist.
- **Data Contract**:
  - Email uniqueness enforced at database level with `409 Conflict` status code.
  - Roles standardized to `DEVELOPER`, `MANAGER`, `QA`.
- **Action Item**: Task Service will validate `assignedUserId` against this endpoint before task creation.

---

### [2026-08-14] Milestone 2: Distributed Failure & Timeout Simulation
**Participants**: Task Service Team, Ops / Infrastructure Team  
**Topic**: Preventing cascading failures and request hanging when User Service is down.
- **Incident Simulated**: User Service was killed while Task Service received task creation requests with `assignedUserId`.
- **Finding**: Task Service blocked threads waiting on default HTTP client socket timeouts (60s), exhausting Tomcat worker threads.
- **Resolution**:
  1. Configured `RestTemplate` in Task Service with explicit `connectTimeout: 3000ms` and `readTimeout: 3000ms`.
  2. Implemented graceful fallback: intercept `ResourceAccessException` / `RestClientException` and return immediate HTTP `503 Service Unavailable` with message: `"User Service is currently unavailable. Unable to validate assigned user."`.
- **Result**: Thread pool starvation prevented; caller receives immediate actionable response.

---

### [2026-08-18] Milestone 3: Monitoring & Synthetic SLA Monitoring
**Participants**: Ops / Platform Team, Core Services  
**Topic**: Monitoring polling rate and database overhead.
- **Decision**: Monitoring Service will execute `@Scheduled` health check sweeps every 30 seconds across `http://localhost:8081/health` and `http://localhost:8082/health`.
- **Storage Strategy**: Store timestamp, response time in ms, and status (`UP` / `DOWN`) in `monitoringdb`.
- **Index Optimization**: Added composite index on `(service_name, timestamp DESC)` to ensure sub-millisecond retrieval on `/metrics/{serviceName}` and summary queries.

---

### [2026-08-22] Milestone 4: Statistical Anomaly Detection
**Participants**: Data & Ops Engineering  
**Topic**: Alerting on latency degradation without hardcoded thresholds.
- **Approach**: Python automation script (`anomaly_detector.py`) computes rolling Gaussian distribution ($\mu + 2\sigma$). Any health poll latency exceeding $2\sigma$ above the mean is automatically flagged as an anomaly.
