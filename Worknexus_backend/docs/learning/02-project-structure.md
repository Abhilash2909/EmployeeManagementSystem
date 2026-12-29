# 2. Project Structure — Every Folder Explained

All Java code lives under `src/main/java/com/abhi/employment/`. The package name `com.abhi.employment` is just a unique namespace (reverse domain convention). Tests mirror this under `src/test/java/`.

```
com/abhi/employment/
├── EmploymentBackendApplication.java   # main() — boots Spring
├── config/        # Cross-cutting setup beans
├── controller/    # HTTP layer (REST endpoints)
├── dto/           # Data Transfer Objects (API request/response shapes)
├── entity/        # JPA entities (database table mappings)
├── enums/         # Fixed sets of constants (Role, EmployeeStatus)
├── exception/     # Custom exceptions + global handler
├── mapper/        # Entity <-> DTO converters
├── repository/    # Spring Data JPA interfaces (DB access)
├── security/      # JWT + Spring Security plumbing
└── service/       # Business logic (interfaces + impl/)
```

## config/
Holds `@Configuration` classes — these define **beans** (objects Spring manages) and app-wide setup.
- `SecurityConfig.java` — the security rules (which URLs need which roles, password encoder, the filter chain).
- `OpenApiConfig.java` — configures Swagger UI and tells it about JWT auth.
- `DataInitializer.java` creates a local admin when `WORKNEXUS_ADMIN_PASSWORD` is supplied and the admin account does not exist.

## controller/
The **web layer**. Each class is annotated `@RestController` and maps URLs to methods.
- `AuthController.java` — `/api/auth/register`, `/api/auth/login`.
- `EmployeeController.java` — `/api/employees` CRUD + listing.
- `DepartmentController.java` — `/api/departments` CRUD.

Controllers should be **thin**: parse input, call a service, return a response. No business logic here.

## dto/
**Data Transfer Objects** — plain classes describing the JSON your API accepts/returns.
- `EmployeeDto`, `DepartmentDto` — resource shapes.
- `RegisterRequestDto`, `LoginRequestDto`, `JwtResponseDto` — auth payloads.
- `ErrorResponseDto` — the consistent error body.
- `PagedResponseDto<T>` — a generic wrapper for paginated lists.

Why separate from entities? So the API contract is independent of your database schema. You can hide fields (e.g. password), add computed fields (e.g. `departmentName`), and change tables without breaking clients.

## entity/
**JPA entities** — Java classes mapped to database tables via annotations.
- `Employee.java` → `employees` table.
- `Department.java` → `departments` table.
- `User.java` → `users` table (also implements Spring Security's `UserDetails`).

## enums/
A Java `enum` is a type with a fixed set of named values.
- `Role` — `ROLE_ADMIN`, `ROLE_MANAGER`, `ROLE_EMPLOYEE`.
- `EmployeeStatus` — `ACTIVE`, `INACTIVE`, `ON_LEAVE`, `TERMINATED`.

Using enums instead of free-text strings prevents typos and invalid values.

## exception/
- `ResourceNotFoundException.java` — thrown when an id doesn't exist.
- `GlobalExceptionHandler.java` — `@RestControllerAdvice` that catches exceptions across all controllers and converts them into clean JSON error responses with the right status code.

## mapper/
Static helper classes that convert `Entity ↔ DTO`.
- `EmployeeMapper.java`, `DepartmentMapper.java`.

This keeps conversion logic in one place instead of scattered across controllers/services.

## repository/
Interfaces extending `JpaRepository`. Spring Data **generates the implementation at runtime**, giving you `save`, `findById`, `findAll`, `delete`, etc. for free. You only declare custom queries.
- `EmployeeRepository`, `DepartmentRepository`, `UserRepository`.

## security/
Everything JWT/Spring-Security:
- `JwtUtils.java` — create/validate/parse tokens.
- `JwtAuthenticationFilter.java` — runs on every request to read & verify the token.
- `JwtAuthEntryPoint.java` — returns a clean 401 JSON when auth fails.
- `UserDetailsServiceImpl.java` — loads a user from the DB for Spring Security.

## service/
The **business logic layer**.
- Interfaces (`EmployeeService`, `DepartmentService`) define *what* operations exist.
- `impl/EmployeeServiceImpl`, `impl/DepartmentServiceImpl` define *how* (rules, transactions, mapping).

Why an interface + an impl? It's a convention that lets you swap implementations and makes mocking in tests trivial. (More in `08-design-patterns.md`.)

## Non-Java files at the root
- `pom.xml` — Maven build file: dependencies, Java version, plugins.
- `application.properties` (`src/main/resources`) — config (DB URL, JWT secret, etc.) read from environment variables.
- `Dockerfile`, `docker-compose.yml` — containerization.
- `.env.example` — template for secrets/config (never commit the real `.env`).
- `mvnw`, `mvnw.cmd` — the Maven Wrapper, so anyone can build without installing Maven.
