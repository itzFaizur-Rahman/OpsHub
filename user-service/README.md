# User Service (OpsHub)

Microservice responsible for user identities, access roles, and user profile management in OpsHub.

- **Port**: `8081`
- **Database**: `userdb` (MySQL in production / H2 in-memory in dev & test)
- **Role Enum Support**: `DEVELOPER`, `MANAGER`, `QA` with business capability checks

## REST Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/users` | Create a new user |
| `GET` | `/users/{id}` | Retrieve user by ID |
| `GET` | `/users` | List all users |
| `PUT` | `/users/{id}` | Update existing user |
| `DELETE` | `/users/{id}` | Delete user by ID |
| `GET` | `/health` | Health status polled by Monitoring Service |

## Running Locally

```bash
# Build
mvn clean package -pl user-service

# Run with default H2 in-memory DB
java -jar user-service/target/user-service-1.0.0.jar

# Run with MySQL profile
java -Dspring.profiles.active=mysql -jar user-service/target/user-service-1.0.0.jar
```

## Sample Curl Requests

```bash
# Create User
curl -X POST http://localhost:8081/users \
  -H "Content-Type: application/json" \
  -d '{"name": "Alice Smith", "email": "alice@opshub.io", "role": "DEVELOPER"}'

# Get User
curl http://localhost:8081/users/1

# Health Check
curl http://localhost:8081/health
```
