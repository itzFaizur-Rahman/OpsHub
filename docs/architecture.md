# OpsHub Architecture Documentation

## 1. System Overview

OpsHub is a microservices-based Task Management and Performance Monitoring platform designed following cloud-native distributed architecture patterns.

```
┌──────────────────────────────────────────────────────────┐
│                    Clients / Postman                     │
│               OpsHub Live Web UI (:8083)                 │
└──────────────┬───────────────────┬───────────────────────┘
               │                   │
               ▼                   ▼
     ┌──────────────────┐ ┌──────────────────┐
     │   User Service   │ │   Task Service   │
     │    (Port 8081)   │ │    (Port 8082)   │
     └────────┬─────────┘ └────────┬─────────┘
              │                    │
              │ REST Validation    │ (HTTP RestTemplate)
              └────────────────────┘
              ▲                    ▲
              │                    │
     ┌────────┴────────────────────┴─────────┐
     │          Monitoring Service           │
     │             (Port 8083)               │
     │    @Scheduled Health & Latency Poll   │
     └──────────────────┬────────────────────┘
                        │
                        ▼
┌──────────────────────────────────────────────────────────┐
│          Database Isolation (One DB Per Service)         │
│  ┌────────────────┐ ┌────────────────┐ ┌───────────────┐ │
│  │     userdb     │ │     taskdb     │ │ monitoringdb  │ │
│  └────────────────┘ └────────────────┘ └───────────────┘ │
└──────────────────────────────────────────────────────────┘
```

---

## 2. Microservice Boundaries & Database Isolation

A foundational tenet of real-world microservices is **Database per Service**. No service directly accesses another service's tables or database schemas. 

| Service | Port | Database Schema | Primary Responsibilities |
|---|---|---|---|
| **User Service** | `8081` | `userdb` | User identity, access roles (`DEVELOPER`, `MANAGER`, `QA`), profile CRUD, email uniqueness enforcement. |
| **Task Service** | `8082` | `taskdb` | Polymorphic task management (`BugTask`, `FeatureTask`), state lifecycle (`TODO` $\rightarrow$ `IN_PROGRESS` $\rightarrow$ `DONE`), Strategy-based notifications, cross-service validation. |
| **Monitoring Service** | `8083` | `monitoringdb` | Scheduled synthetic health checks (every 30s), latency metrics ingestion, statistical aggregations, real-time Chart.js dashboard. |

### Why Database-per-Service?
1. **Loose Coupling**: Schema changes in `userdb` never break `task-service` directly. The only contract is the REST API.
2. **Independent Scalability**: High task creation throughput does not lock user tables or compete for connection pool threads.
3. **Independent Deployment**: Any service can be upgraded, restarted, or redeployed without database migration locks impacting peer services.

---

## 3. Cross-Service Communication & Failure Handling

When a task is created with an `assignedUserId`, the Task Service makes a synchronous REST call to `GET http://user-service:8081/users/{id}` to verify that the user exists.

### Resilience Design (Timeout + Fallback)
Distributed systems must be resilient to peer failures. If User Service experiences high latency, network partitioning, or crashes:
- **Strict Client Timeouts**: The `RestTemplate` in Task Service is configured with a **3-second connection timeout** and **3-second read timeout**.
- **Service Unavailable Fallback (HTTP 503)**: Rather than hanging or throwing unhandled socket timeout exceptions that cause cascading failure, Task Service intercepts connection and socket errors and immediately returns a clean `503 Service Unavailable`:
  ```json
  {
    "status": 503,
    "error": "Service Unavailable",
    "message": "User Service is currently unavailable. Unable to validate assigned user.",
    "path": "/tasks"
  }
  ```

---

## 4. Design Patterns Implemented

1. **Inheritance & Single Table Polymorphism**:
   - `Task` abstract base entity with `BugTask` and `FeatureTask` subclasses stored in a single table using JPA `@DiscriminatorColumn(name = "task_type")`.
2. **Strategy Pattern**:
   - `NotificationStrategy` interface decoupling notification transport logic from domain logic (`ConsoleNotificationStrategy` and `EmailNotificationStrategy`).
3. **Synthetic Polling Engine**:
   - Spring `@Scheduled` cron/fixed-rate daemon polling `/health` endpoints and persisting latency timeseries records.
4. **Statistical Anomaly Detection**:
   - Rolling sample analysis detecting latency outliers $> \mu + 2\sigma$ in operations.
