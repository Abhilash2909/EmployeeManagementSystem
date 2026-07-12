# 7. Validation & Error Handling

A professional API never crashes with an ugly stack trace. It validates input and returns clear, consistent errors. This file explains how.

## Bean Validation (input validation)

We annotate **DTO fields** with constraints. File: `dto/EmployeeDto.java`
```java
@NotBlank(message = "First name is required")
@Size(max = 50, message = "First name cannot exceed 50 characters")
private String firstName;

@NotBlank @Email(message = "Email must be valid")
private String email;

@Pattern(regexp = "^[+]?[0-9]{7,15}$", message = "Phone number must be valid")
private String phone;

@DecimalMin(value = "0.0", inclusive = false, message = "Salary must be positive")
private BigDecimal salary;
```

Common constraints:
| Annotation | Checks |
|------------|--------|
| `@NotNull` | not null |
| `@NotBlank` | not null and not just whitespace (for Strings) |
| `@NotEmpty` | not null and not empty (collections/strings) |
| `@Size(min,max)` | length/size range |
| `@Email` | valid email format |
| `@Pattern(regexp)` | matches a regular expression |
| `@Min`/`@Max`, `@DecimalMin`/`@DecimalMax` | numeric bounds |

These only run when you ask for them. In the controller:
```java
public ResponseEntity<EmployeeDto> createEmployee(@Valid @RequestBody EmployeeDto dto) { ... }
```
`@Valid` tells Spring to validate the DTO *before* the method body runs. If anything fails, Spring throws a `MethodArgumentNotValidException` — and our global handler turns it into a 400.

> **Two layers of validation.** Bean Validation guards *format* (required, length, pattern). The **service** guards *business rules* (e.g. "email must be unique" — something you can only know by querying the DB). Both matter.

## Global exception handling

Without a central handler, every controller would need try/catch and would return inconsistent errors. Instead we use one class.

File: `exception/GlobalExceptionHandler.java`
```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponseDto> handleNotFound(...) { /* 404 */ }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDto> handleValidation(...) { /* 400 + field map */ }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponseDto> handleConflict(...) { /* 409 */ }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponseDto> handleForbidden(...) { /* 403 */ }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDto> handleGeneric(...) { /* 500 */ }
}
```

How it works:
- `@RestControllerAdvice` makes this class apply to **all** controllers globally.
- Each `@ExceptionHandler(SomeException.class)` method catches that exception type **anywhere** in the app and builds a response.
- Methods are matched most-specific-first; the `Exception.class` one is the catch-all safety net.

## The consistent error shape

File: `dto/ErrorResponseDto.java` — every error looks the same:
```json
{
  "status": 400,
  "error": "Validation Failed",
  "message": "One or more fields have validation errors",
  "path": "/api/employees",
  "timestamp": "2025-01-01T12:00:00",
  "validationErrors": {
    "email": "Email must be valid",
    "firstName": "First name is required"
  }
}
```
`validationErrors` (a field→message map) only appears for validation failures. The frontend uses exactly this structure to show inline field errors (see the React `EmployeeComponent`).

## How status codes map to exceptions here

| Exception | HTTP status | When |
|-----------|-------------|------|
| `ResourceNotFoundException` | 404 Not Found | id doesn't exist |
| `MethodArgumentNotValidException` | 400 Bad Request | `@Valid` failed |
| `IllegalArgumentException` | 409 Conflict | duplicate email/department |
| `AccessDeniedException` | 403 Forbidden | logged in but wrong role |
| (auth failure, handled by entry point) | 401 Unauthorized | missing/invalid token |
| anything else | 500 Internal Server Error | unexpected bug |

## Why throw exceptions instead of returning error objects?

Throwing lets the **happy path** stay clean and linear (no error-checking clutter), while the handler deals with failures in one place. This is idiomatic Java/Spring and a hallmark of well-structured services.
