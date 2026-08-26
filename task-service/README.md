# Task Service (OpsHub)

Microservice responsible for managing polymorphic tasks (Bugs & Features), dispatching task notifications via Strategy Pattern, and conducting cross-service validation against User Service.

- **Port**: `8082`
- **Database**: `taskdb` (MySQL in production / H2 in-memory in dev & test)
- **Inheritance & Polymorphism**: Single Table Inheritance (`BugTask` and `FeatureTask`)
- **Strategy Pattern**: `NotificationStrategy` (`ConsoleNotificationStrategy` and `EmailNotificationStrategy`)
- **Inter-Service Resilience**: Calls `User Service` (`:8081`) with strict timeouts (3s) and an explicit `503 Service Unavailable` fallback when User Service is down.

## REST Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/tasks` | Create Bug or Feature task (cross-service validates assigned user) |
| `GET` | `/tasks/{id}` | Retrieve task by ID |
| `GET` | `/tasks` | List all tasks |
| `GET` | `/tasks?status=TODO` | Filter tasks by status (`TODO`, `IN_PROGRESS`, `DONE`) |
| `PUT` | `/tasks/{id}/status` | Update task status transition |
| `DELETE` | `/tasks/{id}` | Delete task |
| `GET` | `/health` | Health status polled by Monitoring Service |

## Running Locally

```bash
# Build
mvn clean package -pl task-service

# Run with default H2 in-memory DB
java -jar task-service/target/task-service-1.0.0.jar

# Run with MySQL profile
java -Dspring.profiles.active=mysql -jar task-service/target/task-service-1.0.0.jar
```

## Sample Curl Requests

```bash
# Create Bug Task
curl -X POST http://localhost:8082/tasks \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Database connection leak",
    "description": "Connections not returned to pool during failover",
    "taskType": "BUG",
    "severity": "CRITICAL",
    "stepsToReproduce": "1. Kill primary db\n2. Observe pool exhaustion",
    "assignedUserId": 1,
    "notificationChannel": "CONSOLE"
  }'

# Create Feature Task
curl -X POST http://localhost:8082/tasks \
  -H "Content-Type: application/json" \
  -d '{
    "title": "OAuth2 Social Login",
    "description": "Allow GitHub login",
    "taskType": "FEATURE",
    "storyPoints": 5,
    "targetRelease": "v2.0",
    "assignedUserId": 1,
    "notificationChannel": "EMAIL"
  }'

# Filter by Status
curl http://localhost:8082/tasks?status=TODO

# Transition Status
curl -X PUT http://localhost:8082/tasks/1/status \
  -H "Content-Type: application/json" \
  -d '{"status": "IN_PROGRESS"}'
```
