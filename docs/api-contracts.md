# OpsHub API Contracts & Integration Guide

This document defines the REST API contracts across all microservices in the OpsHub platform.

---

## 1. User Service (`:8081`)

Base URL: `http://localhost:8081`

### 1.1 Create User
- **Method**: `POST`
- **Path**: `/users`
- **Request Body**:
  ```json
  {
    "name": "Alice Smith",
    "email": "alice.smith@opshub.io",
    "role": "DEVELOPER"
  }
  ```
- **Responses**:
  - `201 Created`:
    ```json
    {
      "id": 1,
      "name": "Alice Smith",
      "email": "alice.smith@opshub.io",
      "role": "DEVELOPER",
      "roleTitle": "Software Developer"
    }
    ```
  - `400 Bad Request`: Validation failure (empty name, invalid email format, missing role).
  - `409 Conflict`: Email already in use.

### 1.2 Get User by ID
- **Method**: `GET`
- **Path**: `/users/{id}`
- **Responses**:
  - `200 OK`: User JSON
  - `404 Not Found`: If user ID does not exist.

### 1.3 List All Users
- **Method**: `GET`
- **Path**: `/users`
- **Responses**:
  - `200 OK`: Array of user objects.

### 1.4 Update User
- **Method**: `PUT`
- **Path**: `/users/{id}`
- **Request Body**: Same as Create User.
- **Responses**:
  - `200 OK`: Updated User JSON
  - `404 Not Found` / `409 Conflict`

### 1.5 Delete User
- **Method**: `DELETE`
- **Path**: `/users/{id}`
- **Responses**:
  - `204 No Content`
  - `404 Not Found`

### 1.6 Health Check
- **Method**: `GET`
- **Path**: `/health`
- **Response `200 OK`**:
  ```json
  {
    "status": "UP",
    "service": "user-service",
    "timestamp": "2026-08-26T07:40:00Z"
  }
  ```

---

## 2. Task Service (`:8082`)

Base URL: `http://localhost:8082`

### 2.1 Create Task (Polymorphic)
- **Method**: `POST`
- **Path**: `/tasks`

**Option A: Create Bug Task**
```json
{
  "title": "Null Pointer on Checkout",
  "description": "Cart token is null after session timeout",
  "taskType": "BUG",
  "severity": "CRITICAL",
  "stepsToReproduce": "1. Add item\n2. Wait for session timeout\n3. Click Pay",
  "assignedUserId": 1,
  "notificationChannel": "EMAIL"
}
```

**Option B: Create Feature Task**
```json
{
  "title": "Support Dark Mode UI",
  "description": "Add dark mode toggle to navigation header",
  "taskType": "FEATURE",
  "storyPoints": 5,
  "targetRelease": "v2.1.0",
  "assignedUserId": 2,
  "notificationChannel": "CONSOLE"
}
```

- **Responses**:
  - `201 Created`: Full Task JSON with discriminator fields.
  - `400 Bad Request`: Validation failure or non-existent `assignedUserId`.
  - `503 Service Unavailable`: User Service is unreachable/down during validation.

### 2.2 Get Task by ID
- **Method**: `GET`
- **Path**: `/tasks/{id}`
- **Responses**:
  - `200 OK`: Task JSON
  - `404 Not Found`: Task ID not found.

### 2.3 List Tasks (With Optional Status Filtering)
- **Method**: `GET`
- **Path**: `/tasks` or `/tasks?status=TODO` (Options: `TODO`, `IN_PROGRESS`, `DONE`)
- **Responses**:
  - `200 OK`: Array of task objects.

### 2.4 Transition Task Status
- **Method**: `PUT`
- **Path**: `/tasks/{id}/status`
- **Request Body**:
  ```json
  {
    "status": "IN_PROGRESS"
  }
  ```
- **Responses**:
  - `200 OK`: Updated Task JSON
  - `400 Bad Request`: Invalid transition

### 2.5 Delete Task
- **Method**: `DELETE`
- **Path**: `/tasks/{id}`
- **Responses**:
  - `204 No Content`
  - `404 Not Found`

### 2.6 Health Check
- **Method**: `GET`
- **Path**: `/health`
- **Response `200 OK`**: `{"status": "UP", "service": "task-service", "timestamp": "..."}`

---

## 3. Monitoring Service (`:8083`)

Base URL: `http://localhost:8083`

### 3.1 Get Service Metrics
- **Method**: `GET`
- **Path**: `/metrics/{serviceName}?limit=50`
- **Example**: `/metrics/user-service`
- **Response `200 OK`**:
  ```json
  [
    {
      "id": 105,
      "serviceName": "user-service",
      "timestamp": "2026-08-26T07:45:00Z",
      "responseTimeMs": 14,
      "status": "UP"
    }
  ]
  ```

### 3.2 Get Service Summary
- **Method**: `GET`
- **Path**: `/metrics/{serviceName}/summary`
- **Response `200 OK`**:
  ```json
  {
    "serviceName": "user-service",
    "avgResponseTimeMs": 18.42,
    "minResponseTimeMs": 11.0,
    "maxResponseTimeMs": 42.0,
    "uptimePercentage": 100.0,
    "totalChecks": 50,
    "upCount": 50,
    "downCount": 0,
    "currentStatus": "UP",
    "lastCheckedAt": "2026-08-26T07:45:30Z"
  }
  ```

### 3.3 Web Dashboard
- **Method**: `GET`
- **Path**: `/dashboard`
- **Response `200 OK`**: Serves HTML5 / Chart.js dashboard.
