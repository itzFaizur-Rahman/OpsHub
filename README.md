# OpsHub — Microservices Task Management & Performance Monitoring Platform

OpsHub is an enterprise-style, microservices-based distributed platform designed with three decoupled Spring Boot 3.x services, strict database-per-service isolation, fault-tolerant inter-service communication with circuit-style fallback handling, scheduled synthetic latency polling, an interactive real-time HTML5/Chart.js monitoring dashboard, and automated Python operational scripts.

---

## 1. Architectural Architecture & Principles

```
┌────────────────────────────────────────────────────────┐
│                   Clients / Postman                    │
│             OpsHub Live Web UI (:8083)                 │
└──────────────┬──────────────────┬──────────────────────┘
               │                  │
               ▼                  ▼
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
┌────────────────────────────────────────────────────────┐
│        Database Isolation (One DB Per Service)         │
│  ┌────────────────┐ ┌────────────────┐ ┌─────────────┐ │
│  │     userdb     │ │     taskdb     │ │monitoringdb │ │
│  └────────────────┘ └────────────────┘ └─────────────┘ │
└────────────────────────────────────────────────────────┘
```

### Core Design Decisions

1. **Database-per-Service Isolation**: Each service owns its own database schema (`userdb`, `taskdb`, `monitoringdb`). No service reaches directly into another service's tables. Services communicate exclusively through REST APIs.
2. **Object-Oriented Programming (OOP) Showcase**:
   - **Rich Enums**: `Role` (`DEVELOPER`, `MANAGER`, `QA`) with encapsulated capabilities (`canApproveTasks`).
   - **Polymorphism via Single Table Inheritance**: `Task` abstract base entity extended by `BugTask` (with `severity`, `stepsToReproduce`) and `FeatureTask` (with `storyPoints`, `targetRelease`).
   - **Strategy Pattern**: `NotificationStrategy` interface with `ConsoleNotificationStrategy` and `EmailNotificationStrategy` decoupled from task lifecycle logic.
3. **Distributed Resilience (Timeout + 503 Fallback)**:
   - When creating a task with an `assignedUserId`, Task Service calls `User Service` (`GET /users/{id}`) over REST.
   - Built with strict **3-second connection & read timeouts**.
   - If User Service is down or times out, Task Service intercepts the connection failure and immediately returns **`503 Service Unavailable`** with message: `"User Service is currently unavailable. Unable to validate assigned user."`, preventing worker thread pool starvation.
4. **Synthetic Performance Monitoring**:
   - Monitoring Service uses `@Scheduled(fixedRate = 30000)` to continuously poll `/health` on User and Task services.
   - Measures response latency in milliseconds and records `UP`/`DOWN` status.
   - Serves an interactive **HTML5 + Chart.js dashboard** at `http://localhost:8083/dashboard`.
5. **Statistical Anomaly Detection (AI/ML-Adjacent)**:
   - Python automation script computes rolling Gaussian distribution ($\mu + 2\sigma$) over response times, flagging outliers as operational anomalies.

---

## 2. Tech Stack

| Layer | Technology |
|---|---|
| **Language** | Java 17 |
| **Framework** | Spring Boot 3.3.x (Spring Web, Spring Data JPA, Spring Validation) |
| **Databases** | H2 (in-memory default for zero-setup local dev/test) / MySQL 8 (production profile) |
| **Testing** | JUnit 5, Mockito, Spring Boot Test, MockMvc (25 automated tests) |
| **Build Tool** | Maven (Multi-module Monorepo) |
| **Automation** | Python 3 (REST Data Seeder, Health Watchdog, Anomaly Detector) |
| **Frontend** | HTML5, Vanilla JavaScript, Chart.js |
| **API Testing** | Postman Collection (`postman/OpsHub.postman_collection.json`) |

---

## 3. Repository Structure

```
opshub/
├── pom.xml                               # Multi-module root parent POM
├── .gitignore                            # Git ignore rules for Java, Maven, IDEs
├── run-services.ps1                      # PowerShell one-click launcher
├── run-services.bat                      # Windows batch one-click launcher
├── README.md                             # Top-level documentation & interview pitch
│
├── user-service/                         # Microservice 1 (Port 8081, userdb)
│   ├── pom.xml
│   ├── src/main/java/com/opshub/userservice/
│   ├── src/test/java/com/opshub/userservice/
│   └── README.md
│
├── task-service/                         # Microservice 2 (Port 8082, taskdb)
│   ├── pom.xml
│   ├── src/main/java/com/opshub/taskservice/
│   ├── src/test/java/com/opshub/taskservice/
│   └── README.md
│
├── monitoring-service/                   # Microservice 3 (Port 8083, monitoringdb)
│   ├── pom.xml
│   ├── src/main/java/com/opshub/monitoringservice/
│   ├── src/main/resources/static/dashboard.html
│   ├── src/test/java/com/opshub/monitoringservice/
│   └── README.md
│
├── scripts/                              # Python Automation Scripts
│   ├── seed_data.py                      # REST sample data generator
│   ├── health_watchdog.py                # Periodic CLI health checker
│   └── anomaly_detector.py               # 2-Sigma statistical anomaly detector
│
├── docs/                                 # Engineering Documentation
│   ├── architecture.md                   # System diagram & database-per-service isolation
│   ├── api-contracts.md                  # Comprehensive REST API contracts
│   ├── team-notes.md                     # Simulated cross-team coordination log
│   └── bugs-fixed.md                     # Engineering debugging log & root-cause analysis
│
└── postman/
    └── OpsHub.postman_collection.json    # Complete Postman collection
```

---

## 4. Service-by-Service Breakdown

### 4.1 User Service (`:8081`)
- **Domain Entity**: `User` (`id`, `name`, `email` [unique], `role`).
- **Role Enum**: `DEVELOPER`, `MANAGER`, `QA`.
- **Endpoints**:
  - `POST /users` — Create user (201 Created)
  - `GET /users/{id}` — Get user by ID (200 OK or 404 Not Found)
  - `GET /users` — List all users (200 OK)
  - `PUT /users/{id}` — Update user (200 OK)
  - `DELETE /users/{id}` — Delete user (204 No Content)
  - `GET /health` — Health check endpoint (`{"status": "UP", "service": "user-service"}`)
- **Exception Handling**: Custom `UserNotFoundException`, `DuplicateEmailException`, and `@RestControllerAdvice` global exception handler returning formatted `ErrorResponse` DTOs.

### 4.2 Task Service (`:8082`)
- **Domain Entities (Inheritance & Polymorphism)**:
  - Base `Task` (`id`, `title`, `description`, `status`, `assignedUserId`, `createdAt`, `taskType`).
  - `BugTask` (`severity`: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`, `stepsToReproduce`).
  - `FeatureTask` (`storyPoints`, `targetRelease`).
- **Design Pattern**: Strategy Pattern for notifications (`ConsoleNotificationStrategy` and `EmailNotificationStrategy`).
- **Endpoints**:
  - `POST /tasks` — Create Bug or Feature task (validates assigned user against User Service)
  - `GET /tasks/{id}` — Fetch task by ID
  - `GET /tasks` or `GET /tasks?status=TODO` — List tasks with status filtering
  - `PUT /tasks/{id}/status` — Status transition (`TODO` $\rightarrow$ `IN_PROGRESS` $\rightarrow$ `DONE`)
  - `DELETE /tasks/{id}` — Delete task
  - `GET /health` — Health status
- **Cross-Service Resilience**: Handles User Service downtime gracefully by returning HTTP `503 Service Unavailable` with fallback message instead of hanging.

### 4.3 Monitoring Service (`:8083`)
- **Scheduled Polling**: `@Scheduled(fixedRate = 30000)` calls `GET /health` on User Service and Task Service.
- **Metrics Storage**: Records timestamp, latency in ms, and status in `monitoringdb`.
- **Endpoints**:
  - `GET /metrics/{serviceName}` — Recent health check records
  - `GET /metrics/{serviceName}/summary` — Summary statistics (avg response time, uptime %, min/max)
  - `GET /metrics/summary` — Combined statistics across all services
  - `GET /dashboard` — Live Chart.js Web Dashboard
  - `GET /health` — Monitoring Service self-health check

---

## 5. Terminal Path & Execution Guide

### Working Directory
Open your terminal (PowerShell or Command Prompt) in the root project folder:
```powershell
cd "c:\Users\Faizu\Desktop\Testing Project"
```

### 5.1 Run Automated Tests (Maven)
Run all 25 unit and integration tests across all modules:
```powershell
mvn test
```

### 5.2 Build & Package Fat JARs
```powershell
mvn clean package -DskipTests
```

### 5.3 Start All 3 Services

**Option A — Using PowerShell Script (Recommended):**
```powershell
.\run-services.ps1
```

**Option B — Using Windows Batch Script:**
```cmd
run-services.bat
```

**Option C — Running Services Manually in Separate Terminals:**
```powershell
# Terminal 1 (Port 8081)
java -jar user-service/target/user-service-1.0.0.jar

# Terminal 2 (Port 8082)
java -jar task-service/target/task-service-1.0.0.jar

# Terminal 3 (Port 8083)
java -jar monitoring-service/target/monitoring-service-1.0.0.jar
```

---

## 6. How to Stop Running Processes

If you need to stop the background services running on ports `8081`, `8082`, or `8083`:

### In PowerShell:
```powershell
# Kill all running Java processes
Stop-Process -Name java -Force -ErrorAction SilentlyContinue

# OR find and kill by specific port (e.g. 8081, 8082, 8083)
Get-NetTCPConnection -LocalPort 8081, 8082, 8083 -ErrorAction SilentlyContinue | ForEach-Object { Stop-Process -Id $_.OwningProcess -Force }
```

### In Command Prompt (cmd):
```cmd
taskkill /F /IM java.exe
```

---

## 7. Python Operational Scripts

Once the services are running, run the Python scripts from the root directory:

### 1. Seed Realistic Data
Creates sample Users (Developers, Managers, QA) and polymorphic Tasks (Bugs and Features) via REST:
```powershell
python scripts/seed_data.py
```

### 2. Real-Time Health Watchdog
Runs periodic sweeps across all `/health` endpoints and outputs real-time alerts:
```powershell
python scripts/health_watchdog.py
```

### 3. Statistical Anomaly Detector
Fetches response-time history, computes mean ($\mu$) and standard deviation ($\sigma$), and flags any reading $> \mu + 2\sigma$:
```powershell
python scripts/anomaly_detector.py
```

---

## 8. Web Dashboard

Open the live performance and health dashboard in your web browser:
**[http://localhost:8083/dashboard](http://localhost:8083/dashboard)**

Features:
- Live response latency graphs for all microservices (Chart.js)
- Real-time `UP`/`DOWN` status pills with heartbeat pulse
- Uptime percentage and average latency summary cards
- Live health check audit log table

---

## 9. How to Push to GitHub

Follow these steps in your terminal to push this project to your GitHub repository:

### Step 1: Initialize Git Repository & Commit
```powershell
cd "c:\Users\Faizu\Desktop\Testing Project"

# Initialize git repository
git init

# Add all files (respecting .gitignore)
git add .

# Make the initial commit
git commit -m "feat: complete OpsHub microservices platform with monitoring and python automation"
```

### Step 2: Set Main Branch & Link Remote Repository
Replace `<YOUR_GITHUB_REPO_URL>` with your GitHub repository URL (e.g., `https://github.com/your-username/opshub.git`):
```powershell
# Rename branch to main
git branch -M main

# Add your GitHub remote repository
git remote add origin <YOUR_GITHUB_REPO_URL>

# Push to GitHub
git push -u origin main
```

---

## 10. 60-Second Interview Elevator Pitch

> *"I built OpsHub, a task management and performance monitoring platform split into three Spring Boot microservices — User, Task, and a Monitoring service that polls the other two and stores response-time and uptime metrics, similar in spirit to a scaled-down Dynatrace.*
> 
> *Each service owns its own database with no shared tables, and services communicate strictly over REST. In the Task service, I implemented polymorphic tasks using Single Table Inheritance for Bugs and Features and a Strategy pattern for notifications.*
> 
> *For inter-service calls, I handled distributed failure modes where Task Service validates assigned users against User Service with strict timeouts and an immediate 503 fallback to prevent thread starvation if User Service is down. I also built a real-time Chart.js monitoring dashboard and Python automation scripts for data seeding, health sweeping, and statistical 2-sigma anomaly detection."*
