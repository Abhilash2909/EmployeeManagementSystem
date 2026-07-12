# 1. The Big Picture

## What is a "backend"?

The **backend** is the server-side program that:
- stores and retrieves data (in a database),
- enforces business rules (e.g. "email must be unique"),
- controls access (who is allowed to do what),
- and exposes an **API** (a set of URLs) that clients (your React app, mobile apps, Postman) can call.

The client never talks to the database directly. It talks to your backend over **HTTP**, and your backend talks to the database. This keeps data safe and rules consistent.

## What is a REST API?

REST is a style of designing APIs around **resources** (nouns) and **HTTP methods** (verbs).

| HTTP method | Meaning | Example in this project |
|-------------|---------|--------------------------|
| `GET` | Read | `GET /api/employees` (list), `GET /api/employees/5` (one) |
| `POST` | Create | `POST /api/employees` |
| `PUT` | Update/replace | `PUT /api/employees/5` |
| `DELETE` | Delete | `DELETE /api/employees/5` |

Data is exchanged as **JSON**:
```json
{ "firstName": "John", "lastName": "Doe", "email": "john@x.com" }
```

Each response has a **status code**:
- `200 OK`, `201 Created` — success
- `400 Bad Request` (validation), `401 Unauthorized` (no/invalid token), `403 Forbidden` (no permission), `404 Not Found`, `409 Conflict` (duplicate)
- `500 Internal Server Error` — something broke

## The life of a single request

Let's trace `POST /api/employees` with a JSON body and a JWT token.

```
1. React sends:  POST http://localhost:8080/api/employees
                 Headers: Authorization: Bearer <token>, Content-Type: application/json
                 Body: { "firstName": "John", ... }

2. Spring Security filter chain intercepts FIRST.
   - JwtAuthenticationFilter reads the token, validates it,
     loads the user, and marks the request as "authenticated".
   - If token is missing/invalid → 401 and we stop here.

3. Spring routes the request to the matching Controller method:
   EmployeeController.createEmployee(...)
   - @Valid triggers Bean Validation on the incoming EmployeeDto.
   - If invalid → GlobalExceptionHandler returns 400 with field errors.

4. Controller calls the Service:
   employeeService.createEmployee(dto)
   - Service checks business rules (e.g. email not already used).
   - Maps the DTO → Employee entity (via EmployeeMapper).
   - Resolves the Department if a departmentId was given.

5. Service calls the Repository:
   employeeRepository.save(entity)
   - Spring Data JPA generates the SQL INSERT and runs it via Hibernate.

6. The saved entity (now with a generated id) flows back up:
   Repository → Service → maps Entity → DTO → Controller.

7. Controller returns ResponseEntity(dto, 201 CREATED).
   Spring serializes the DTO to JSON and sends the HTTP response.
```

The key idea: **each layer has one job** and only talks to its immediate neighbor. This is called **separation of concerns**, and it's why the code is easy to change and test.

## Why so many classes for "just CRUD"?

A beginner tutorial might do everything in one class. That's fine for learning, but real apps separate responsibilities so that:
- you can **test** the business logic without a database,
- you can **change the database** without touching the web layer,
- you can **change the API shape** (DTO) without changing your tables (Entity),
- multiple developers can work without stepping on each other.

This separation is the single most important "senior" habit reflected in this codebase.

## Where the app starts

The entry point is `@/Users/USER/Documents/MyRepos/EMS/EMS_backend/src/main/java/com/abhi/employment/EmploymentBackendApplication.java`.

```java
@SpringBootApplication
public class EmploymentBackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(EmploymentBackendApplication.class, args);
    }
}
```

`@SpringBootApplication` tells Spring to:
- **scan** your packages for components (controllers, services, etc.),
- **auto-configure** sensible defaults (an embedded Tomcat web server, JSON support, a DB connection pool, etc.),
- and **start** the server (default port 8080).

When you run `./mvnw spring-boot:run`, this `main` method boots the whole thing.
