# Employee Management System (EMS) — Backend

A production-style RESTful API for managing employees and departments, built with **Spring Boot 3** and **Java 17**. It features **JWT-based authentication**, **role-based access control**, request validation, pagination/search, centralized error handling, interactive API documentation, and containerized deployment.

## Features

- **JWT authentication** — stateless login/registration with Bearer tokens
- **Role-based access control** — `ROLE_ADMIN`, `ROLE_MANAGER`, `ROLE_EMPLOYEE` enforced at the endpoint level
- **Employee management** — full CRUD with department assignment, status, salary, and audit timestamps
- **Department management** — full CRUD (admin-only writes)
- **Pagination, sorting, search & filtering** — on the employee listing endpoint
- **Bean Validation** — request payload validation with structured error responses
- **Global exception handling** — consistent JSON error bodies via `@RestControllerAdvice`
- **OpenAPI / Swagger UI** — interactive docs with JWT bearer support
- **AI features (local LLM via Ollama)** — natural-language employee search, HR assistant chatbot, and workforce/attrition insights — no API keys, runs offline
- **Dockerized** — `Dockerfile` + `docker-compose.yml` (app + MySQL)
- **Tested** — unit tests (JUnit 5 + Mockito) and a Spring context integration test (H2)

## Tech Stack

| Layer | Technology |
|-------|------------|
| Language | Java 17 |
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
└── ai/            # OllamaClient, AiService, AiController + AI DTOs
```

## Getting Started

### Prerequisites
- Java 17+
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
| `JWT_SECRET` | Base64/hex HMAC secret | _(dev default provided)_ |
| `JWT_EXPIRATION_MS` | Token TTL in ms | `86400000` (24h) |
| `OLLAMA_BASE_URL` | Local Ollama server URL | `http://localhost:11434` |
| `OLLAMA_MODEL` | Model name to use | `llama3.1` |
| `OLLAMA_TIMEOUT_SECONDS` | LLM request timeout | `120` |

> **Note:** Credentials are no longer hardcoded. Set them via environment variables. `.env` is git-ignored.

### Run locally
```bash
./mvnw clean spring-boot:run
```
The app starts on `http://localhost:8080`. On first run, a default admin is seeded:
- **username:** `admin`
- **password:** `admin123`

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
  -d '{"username":"admin","password":"admin123"}'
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

### AI (`/api/ai`) — authenticated, backed by a local Ollama LLM
| Method | Endpoint | Roles | Description |
|--------|----------|-------|-------------|
| POST | `/api/ai/search` | any | Natural-language employee search → structured filters + results |
| POST | `/api/ai/chat` | any | HR assistant chat grounded in aggregate workforce data |
| GET | `/api/ai/insights` | ADMIN, MANAGER | AI-generated workforce & attrition insights |

**Setup:** install [Ollama](https://ollama.com), then:
```bash
ollama serve            # start the local server (port 11434)
ollama pull llama3.1    # pull the model (or set OLLAMA_MODEL to one you have)
```
If Ollama is not running, AI endpoints return **503** with a helpful message; the rest of the API is unaffected.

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
Validation failures additionally include a `validationErrors` map of field -> message. AI endpoints return **503 (AI Service Unavailable)** when the Ollama server cannot be reached.

## License

MIT

