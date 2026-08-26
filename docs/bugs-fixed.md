# OpsHub Debugging Log & Root Cause Analysis (Bugs Fixed)

This document catalogs real architectural and implementation bugs encountered during development, the diagnostic steps taken, and how they were resolved.

---

### Bug 1: Unhandled Socket Timeout Causing Request Thread Starvation in Task Service
- **Symptom**: When User Service was offline, requests to `POST /tasks` took over 60 seconds to fail, quickly exhausting the Tomcat worker thread pool under test load.
- **Root Cause**: The default `RestTemplate` instance has an indefinite connection/socket read timeout if not explicitly configured on the `ClientHttpRequestFactory`.
- **Investigation**: Inspected thread dumps using `jstack` and observed multiple threads stuck in `java.net.SocketInputStream.socketRead0()`.
- **Resolution**:
  - Implemented `RestTemplateConfig` using `RestTemplateBuilder.setConnectTimeout(Duration.ofMillis(3000))` and `setReadTimeout(Duration.ofMillis(3000))`.
  - Added exception mapping in `UserServiceClient` and `GlobalExceptionHandler` returning HTTP `503 Service Unavailable` with clean error JSON.

---

### Bug 2: Single Table Inheritance Polymorphism Serialization Mismatch
- **Symptom**: Creating a `BugTask` or `FeatureTask` via REST endpoint caused Jackson deserialization errors when fields were present in payload but missing in generic `Task` class.
- **Root Cause**: Base entity `Task` was mapped with `@Inheritance(strategy = InheritanceType.SINGLE_TABLE)`, but DTO conversion needed a unified factory pattern to populate subtype-specific attributes (`severity`, `stepsToReproduce` vs `storyPoints`, `targetRelease`).
- **Resolution**:
  - Created a robust polymorphic `TaskResponse.fromEntity(Task)` builder that checks `instanceof BugTask` and `instanceof FeatureTask` and injects specific attributes accordingly.
  - Used Jackson `@JsonInclude(JsonInclude.Include.NON_NULL)` to omit unused subclass fields from serialized responses.

---

### Bug 3: Slow Metrics Calculation on High Poll History
- **Symptom**: `GET /metrics/{serviceName}/summary` query latency increased linearly as the number of recorded health checks exceeded 10,000.
- **Root Cause**: Database was doing a full table scan without an index on `(service_name, timestamp)`.
- **Investigation**: Enabled SQL logging and examined query execution plan (`EXPLAIN`).
- **Resolution**:
  - Added `@Table(name = "health_checks", indexes = {@Index(name = "idx_service_timestamp", columnList = "service_name, timestamp DESC")})` to `HealthCheck` entity.
  - Constrained summary queries using Spring Data `Pageable` limiting sample size to the most recent $N$ checks.

---

### Bug 4: Browser Cross-Origin Resource Sharing (CORS) Block on Dashboard
- **Symptom**: Fetching `/metrics` from a standalone dashboard or external client resulted in browser CORS policy blocking the response.
- **Resolution**: Added `@CrossOrigin(origins = "*")` across all controllers to allow seamless frontend visualization.
