# Worknexus backend

See the [working demo checklist](../Worknexus_PLAN.md#milestone-4-working-demo) for browser verification and directory measurements. An employee update with `clearDepartment: true` and no department ID removes the assignment. Omitting both preserves the existing assignment.

A production-style RESTful API for managing employees and departments, built with **Spring Boot 3** and **Java 21**. It features **JWT-based authentication**, **role-based access control**, request validation, pagination/search, centralized error handling, interactive API documentation, and containerized deployment.

## Leave

The demo grants 20 weekdays per employee per calendar year. Pending requests preserve the balance. Approval deducts days once and rejection preserves the balance. The backend checks the balance again at approval because another pending request could have used it first.

| Endpoint | Access |
|---|---|
| `GET /api/leave/me?year=YYYY` | Linked employee or manager reads their own balance and history. Omit year to use the current server year. |
| `POST /api/leave/requests` | Linked employee or manager submits their own `startDate` and `endDate` as ISO dates. |
| `GET /api/leave/reviews` | Linked manager lists requests for employees currently assigned to them. |
| `PUT /api/leave/reviews/{id}` | Assigned manager submits `decision` as `APPROVED` or `REJECTED`. Repeating the same decision returns the saved outcome. A different second decision returns 409. |
| `GET /api/leave/assignments` | Admin lists employees and eligible manager accounts. |
| `PUT /api/leave/assignments/{employeeId}` | Admin assigns a linked, active manager by account ID using `reviewerId`. |

When an employee is deleted, their balance and reviewer assignment are removed. Requests and decisions are retained for audit using the employee ID and name recorded at submission. They leave the active reviewer queue. The policy uses the server's local date and counts Monday through Friday, including public holidays. Each year starts with a fresh allowance. See the [UI testing guide](../UI_TEST_GUIDE.md#leave-requests-and-manager-decisions).

## Features

- **JWT authentication** — stateless login/registration with Bearer tokens
- **Role-based access control** — `ROLE_ADMIN`, `ROLE_MANAGER`, `ROLE_EMPLOYEE` enforced at the endpoint level
- **Employee management** — full CRUD with department assignment, status, salary, and audit timestamps
- **Department management** — full CRUD (admin-only writes)
- **Pagination, sorting, search & filtering** — on the employee listing endpoint
- **Bean Validation** — request payload validation with structured error responses
- **Global exception handling** — consistent JSON error bodies via `@RestControllerAdvice`
- **OpenAPI / Swagger UI** — interactive docs with JWT bearer support
- **AI features (Groq by default)** — natural-language employee search, HR assistant chatbot, and workforce/attrition insights
- **Dockerized** — `Dockerfile` + `docker-compose.yml` (app + MySQL)
- **Tested** — unit tests (JUnit 5 + Mockito) and a Spring context integration test (H2)

## Tech Stack

| Layer | Technology |
|-------|------------|
| Language | Java 21 |
| Framework | Spring Boot 3.3 (Web, Data JPA, Security, Validation) |
| Auth | JWT (jjwt 0.12) |
| Database | MySQL 8 (H2 for tests) |
| Docs | SpringDoc OpenAPI 2.5 |
| Build | Maven |
| Container | Docker / Docker Compose |
| Testing | JUnit 5, Mockito, AssertJ |

## Architecture

Layered architecture: `Controller -> Service -> Repository -> Database`, with DTOs and mappers isolating the API contract from JPA entities.

```
src/main/java/com/abhi/employment/
├── config/        # SecurityConfig, OpenApiConfig, DataInitializer
├── controller/    # AuthController, EmployeeController, DepartmentController
├── dto/           # Request/response DTOs (validated)
├── entity/        # JPA entities: Employee, Department, User
├── enums/         # Role, EmployeeStatus
├── exception/     # ResourceNotFoundException, GlobalExceptionHandler
├── mapper/        # Entity <-> DTO mappers
├── repository/    # Spring Data JPA repositories (+ EmployeeSpecifications)
├── security/      # JwtUtils, JwtAuthenticationFilter, JwtAuthEntryPoint, UserDetailsServiceImpl
├── service/       # Service interfaces + impl
└── ai/            # OpenAiClient, AiService, AiController + AI DTOs
```

## Getting Started

### Prerequisites
- Java 21+
- Maven 3.9+ (or use the bundled `./mvnw`)
- MySQL 8 (or use Docker Compose)

### Configuration
Configuration is driven by environment variables (with sensible local defaults). Copy the example file and adjust:

```bash
cp .env.example .env
```

| Variable | Description | Default |
|----------|-------------|---------|
| `DB_URL` | JDBC URL | `jdbc:mysql://localhost:3306/ems` |
| `DB_USERNAME` | DB user | `root` |
| `DB_PASSWORD` | DB password | _(empty)_ |
| `SERVER_PORT` | App port | `8080` |
| `JWT_SECRET` | Base64 HMAC key generated with openssl rand -base64 32 | Required |
| `JWT_EXPIRATION_MS` | Token TTL in ms | `86400000` (24h) |
| `WORKNEXUS_AI_PROVIDER` | AI provider | groq |
| `GROQ_API_KEY` | Server credential for Groq | A blank selected key disables model requests |
| `GROQ_MODEL` | Groq Responses model | openai/gpt-oss-20b |
| `WORKNEXUS_AI_TIMEOUT_SECONDS` | Provider read timeout | 45, with `OPENAI_TIMEOUT_SECONDS` accepted as a fallback |

> **Note:** Credentials are no longer hardcoded. Set them via environment variables. `.env` is git-ignored.

### Run locally
```bash
./mvnw clean spring-boot:run
```
The default API port is 8080. The [local demo setup](../LOCAL_SETUP.md#run-without-containers) uses port 8081 and MySQL schema `worknexus_dev`. See [Seed local demo data](../LOCAL_SETUP.md#seed-local-demo-data) for sample accounts and leave requests. Optional first startup with WORKNEXUS_ADMIN_PASSWORD set creates this account if absent:
- **username:** `admin`
- **password:** your WORKNEXUS_ADMIN_PASSWORD (12+ characters). Remove from the environment afterwards.

### Run with Docker
```bash
docker compose up --build
```
This launches MySQL and the backend together.

### Run tests
```bash
./mvnw test
```

## API Documentation

Once running, open the interactive Swagger UI:
- **Swagger UI:** http://localhost:8080/swagger-ui.html
- **OpenAPI spec:** http://localhost:8080/api-docs

Click **Authorize** and paste your JWT (from `/api/auth/login`) to call secured endpoints.

## API Reference

### Authentication (`/api/auth`) — public
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/auth/register` | Register a new user |
| POST | `/api/auth/login` | Authenticate and receive a JWT |

```bash
# Login
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"YOUR_BOOTSTRAP_PASSWORD"}'
```

### Employees (`/api/employees`) — authenticated
| Method | Endpoint | Roles | Description |
|--------|----------|-------|-------------|
| GET | `/api/employees` | ADMIN, MANAGER, EMPLOYEE | List (paginated/searchable) |
| GET | `/api/employees/{id}` | ADMIN, MANAGER, EMPLOYEE | Get by id |
| POST | `/api/employees` | ADMIN, MANAGER | Create |
| PUT | `/api/employees/{id}` | ADMIN, MANAGER | Update |
| DELETE | `/api/employees/{id}` | ADMIN, MANAGER | Delete |

**Query params** for listing: `pageNo`, `pageSize`, `sortBy`, `sortDir`, `keyword`, `departmentId`, `status`.

```bash
curl "http://localhost:8080/api/employees?pageNo=0&pageSize=10&sortBy=lastName&sortDir=asc&keyword=john&status=ACTIVE" \
  -H "Authorization: Bearer <token>"
```

### Departments (`/api/departments`) — authenticated
| Method | Endpoint | Roles | Description |
|--------|----------|-------|-------------|
| GET | `/api/departments` | ADMIN, MANAGER, EMPLOYEE | List all |
| GET | `/api/departments/{id}` | ADMIN, MANAGER, EMPLOYEE | Get by id |
| POST | `/api/departments` | ADMIN | Create |
| PUT | `/api/departments/{id}` | ADMIN | Update |
| DELETE | `/api/departments/{id}` | ADMIN | Delete |

### AI (`/api/ai`) — authenticated, uses Groq by default
| Method | Endpoint | Roles | Description |
|--------|----------|-------|-------------|
| POST | `/api/ai/search` | any | Natural-language employee search → structured filters + results |
| POST | `/api/ai/chat` | any authenticated | Workforce chat, cited leave policy, and linked employee or manager balance and preview |
| GET | `/api/ai/leave/balance?year=YYYY` | linked employee or manager | Read the caller's own balance. Omit year for the current server year. |
| GET | `/api/ai/leave/policy` | employee or manager | Demo policy summary and source link |
| GET | `/api/ai/leave/policy/source/v1` | public | Version 1 of the demo policy |
| POST | `/api/ai/leave/preview` | linked employee or manager | Validate exact `startDate` and `endDate` and return a preview valid for ten minutes |
| POST | `/api/ai/leave/confirm` | preview owner | Submit the dates stored on the server using `previewId`. A retry returns the same request. |
| GET | `/api/ai/insights` | ADMIN, MANAGER | AI-generated workforce & attrition insights |

See [AI provider setup](../OPENAI_SETUP.md).

```bash
# Natural-language search
curl -X POST http://localhost:8080/api/ai/search \
  -H "Authorization: Bearer <token>" -H "Content-Type: application/json" \
  -d '{"query":"active engineers earning over 80000"}'
```

## Error Responses

All errors return a consistent JSON shape:
```json
{
  "status": 404,
  "error": "Not Found",
  "message": "Employee does not exist with the given id: 99",
  "path": "/api/employees/99",
  "timestamp": "2025-01-01T12:00:00"
}
```
Validation failures additionally include a `validationErrors` map of field -> message. Model-backed AI endpoints return **503 (AI Service Unavailable)** when the configured provider cannot be reached.

## License

MIT


See the [MySQL migration and restore guide](docs/database-migrations.md) before starting against an existing database.
