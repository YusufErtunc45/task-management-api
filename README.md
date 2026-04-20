# Task Management API

REST API for tasks, projects, users and collaboration features (coursework / phase-based prompt pack).  
Current progress: **Phase 1 → Phase 7.5 completed** (services, JWT security, controllers, pagination/search, optional features, tests, and coverage reporting).

## Technology stack

- Java 17
- Spring Boot 3.2.x (Web, Data JPA, Security, Validation, Scheduling)
- PostgreSQL (prod profile) / H2 (dev profile)
- JWT (JJWT 0.12.x, HS512)
- SpringDoc OpenAPI 3 (Swagger UI)
- Lombok
- JUnit 5 + Mockito + MockMvc

## Prerequisites

- JDK 17 (JAVA_HOME set)
- Internet access on first run (Maven Wrapper downloads Maven)
- Optional: PostgreSQL for `prod`

## Run (dev / H2)

### Windows (CMD)

```bat
cd /d c:\Users\LENOVO\Desktop\Task_manager
mvnw.cmd clean test
mvnw.cmd spring-boot:run
```

(If your folder is named differently, e.g. `task-management-api-master`, use that path instead.)

### Windows (PowerShell)

```powershell
Set-Location c:\Users\LENOVO\Desktop\Task_manager
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

Example for this repo clone:

```powershell
Set-Location c:\Users\yusuf\Desktop\task-management-api-master
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

Default profile is **`dev`** (see `src/main/resources/application.properties`) which uses **H2 in-memory**, creates schema (`ddl-auto=create-drop`) and loads sample data from `data.sql`. On `dev`, `DevDataSeeder` (`CommandLineRunner`) runs after startup: if no users exist (e.g. SQL init disabled), it inserts `admin` and `jdoe` with password `password`; otherwise it logs and skips so `data.sql` remains the source of truth.

## Run (prod / PostgreSQL)

1. Set env vars (example):

```bat
set SPRING_PROFILES_ACTIVE=prod
set DATABASE_URL=jdbc:postgresql://localhost:5432/task_management
set DATABASE_USER=postgres
set DATABASE_PASSWORD=postgres
set JWT_SECRET=<64+ byte random secret>
```

2. Start:

```bat
cd /d c:\Users\LENOVO\Desktop\Task_manager
mvnw.cmd spring-boot:run
```

Notes:
- `application-prod.properties` uses `ddl-auto=validate`. Create/migrate tables before running in prod (Flyway is recommended).
- Phase 6.3 added **Task soft-delete columns** (`tasks.deleted`, `tasks.deleted_at`) which must exist in PostgreSQL.
- **Project soft-delete columns** (`projects.deleted`, `projects.deleted_at`) must also exist when using `validate` (add them via migration or DDL before first prod run).

## Swagger / OpenAPI

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## Authentication (JWT)

### Flow
- **Register/Login** returns `AuthResponse` with:
  - `accessToken` (use in `Authorization: Bearer <accessToken>`)
  - `refreshToken` (only for `/api/auth/refresh`)
- **Refresh token** is explicitly rejected as a Bearer API token (only access token is accepted by the filter).

### Sample (cURL)

Register:

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"newuser","email":"newuser@example.com","password":"Test123!@","firstName":"New","lastName":"User"}'
```

Login:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"jdoe","password":"password"}'
```

Use token:

```bash
curl http://localhost:8080/api/auth/me \
  -H "Authorization: Bearer <ACCESS_TOKEN>"
```

## API endpoints overview

### Public
- `GET /api/health`, `GET /api`, `GET /api/info`
- `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/refresh`
- Swagger endpoints (`/swagger-ui/**`, `/v3/api-docs/**`)

### Authenticated (examples)
- `GET /api/auth/me`
- `POST /api/auth/change-password`
- `POST /api/auth/logout`

### Projects
- `POST /api/projects`
- `GET /api/projects` (paged)
- `GET /api/projects/{id}`
- `PUT /api/projects/{id}`
- `DELETE /api/projects/{id}` (soft delete; owner or admin)
- `POST /api/projects/{id}/members/{userId}`
- `DELETE /api/projects/{id}/members/{userId}`
- `GET /api/projects/{id}/members` (paged)
- `GET /api/projects/{id}/export?format=csv`

### Tasks
- `POST /api/projects/{projectId}/tasks`
- `GET /api/projects/{projectId}/tasks` (paged + filters; optional `dueDateFrom` / `dueDateTo` ISO-8601)
- `GET /api/tasks` (paged list; same filters as search — e.g. `?page=0&size=10&sort=dueDate,desc`)
- `GET /api/tasks/search` (optional `q`, `status`, `priority`, `projectId`, `dueDateFrom`, `dueDateTo`, pagination)
- `GET /api/tasks/{id}`
- `PUT /api/tasks/{id}`
- `DELETE /api/tasks/{id}` (soft delete; creator or admin)
- `PUT /api/tasks/{id}/status`
- `PUT /api/tasks/{id}/priority`
- `PUT /api/tasks/{id}/assign`
- `GET /api/users/{userId}/tasks` (paged)

### Comments
- `POST /api/tasks/{taskId}/comments`
- `GET /api/tasks/{taskId}/comments`
- `PUT /api/comments/{id}`
- `DELETE /api/comments/{id}`
- `POST /api/comments/{id}/like`
- `POST /api/comments/{id}/unlike`

### Users
- `GET /api/users/{id}` (self or admin)
- `PUT /api/users/{id}` (self or admin)
- `GET /api/users` (ADMIN, paged)
- `DELETE /api/users/{id}` (ADMIN)
- `PUT /api/users/{id}/role` (ADMIN)

### Admin (Phase 6.3)
- `POST /api/admin/tasks/{id}/restore` (ADMIN, restore soft-deleted task)
- `POST /api/admin/projects/{id}/restore` (ADMIN, restore soft-deleted project)

## Optional features implemented (Phase 6.3)

- **Email notifications (stub)**: `LoggingEmailService` logs outgoing “emails”
- **Scheduled jobs**:
  - due-date reminders (cron)
  - soft-delete cleanup (retention days)
- **Soft delete for Tasks and Projects** + admin restore endpoints

## Sample credentials (dev / `data.sql`)

All seeded users share the same password: `password`

| Username | Email | Role |
|---|---|---|
| `admin` | `admin@example.com` | ADMIN |
| `jdoe` | `john.doe@example.com` | USER |

## H2 console (dev only)

- URL: `http://localhost:8080/h2-console`
- JDBC: `jdbc:h2:mem:taskdb` (matches `application-dev.properties`)

## Tests

Run all tests:

```bat
cd /d c:\Users\LENOVO\Desktop\Task_manager
mvnw.cmd clean test
```

## Test coverage (JaCoCo)

Generate tests + coverage report:

```powershell
Set-Location c:\Users\LENOVO\Desktop\Task_manager
.\mvnw.cmd clean test
```

Open HTML report:

- `target/site/jacoco/index.html`

Run verification (compile + tests):

```bat
mvnw.cmd -q clean verify
```

Tip: `verify.cmd` is included for quick local verification on Windows.

## Project structure

```text
src/main/java/com/taskmanagement/
├── TaskManagementApiApplication.java
├── config/           # Security + properties
├── controller/       # REST controllers
├── dto/              # request/response DTOs
├── entity/           # User, Project, Task, Comment, enums
├── exception/        # global handler + custom exceptions
├── repository/       # Spring Data JPA repositories
├── scheduler/        # Phase 6.3 scheduled jobs
├── security/         # JWT provider/filter + principals
├── service/          # business services
└── util/             # mappers + pagination utils
```

## Troubleshooting

- **Cursor OOM**: run Maven from CMD/PowerShell instead of inside Cursor.
- **JWT secret too short**: HS512 requires `JWT_SECRET` to be at least **64 bytes**.
- **Prod schema validate fails**: create missing columns/tables (Flyway recommended).

## Future enhancements

- Real SMTP email delivery (`JavaMailSender`)
- Flyway migrations for PostgreSQL
- More controller integration tests

