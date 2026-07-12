# 8. Design Patterns in This Project

Design patterns are reusable solutions to common problems. You're already using several (some via Spring, some by choice). Knowing their *names* helps in interviews and code reviews.

## Patterns already in the codebase

### 1. Layered (N-tier) Architecture
The whole app is split into Controller / Service / Repository layers, each with one responsibility. This is an **architectural pattern** that enforces separation of concerns.

### 2. Dependency Injection (Inversion of Control)
Spring constructs objects and injects dependencies via constructors (`@RequiredArgsConstructor`). You depend on **interfaces**, not concrete classes. Benefit: loose coupling, easy testing/mocking.

### 3. Repository Pattern
`EmployeeRepository` etc. abstract data access behind an interface. The rest of the app doesn't know or care whether data comes from MySQL, H2, or an in-memory list. Spring Data JPA is a ready-made implementation of this pattern.

### 4. DTO (Data Transfer Object) Pattern
`EmployeeDto`, `DepartmentDto`... carry data across the API boundary, decoupling the external contract from internal entities. (See file 4.)

### 5. Mapper / Translator Pattern
`EmployeeMapper`, `DepartmentMapper` convert Entity ↔ DTO in one place.

### 6. Builder Pattern
Lombok's `@Builder` lets you construct objects readably:
```java
Employee.builder().firstName("John").email("j@x.com").status(ACTIVE).build();
```
Great when objects have many optional fields (avoids huge constructors / telescoping constructors).

### 7. Strategy Pattern (via interfaces)
`PasswordEncoder` is an interface; `BCryptPasswordEncoder` is one strategy. You could swap it for another without changing callers. Same idea with `EmployeeService` ↔ `EmployeeServiceImpl`.

### 8. Filter / Chain of Responsibility
The Spring Security **filter chain** passes a request through ordered filters (including our `JwtAuthenticationFilter`). Each filter handles its concern or passes along — classic Chain of Responsibility.

### 9. Singleton (managed beans)
Spring beans are singletons by default — one shared, stateless instance. Spring manages the lifecycle so you don't hand-roll the pattern.

### 10. Facade (the Service layer)
Each service acts as a facade over multiple repositories/operations, exposing simple methods (`createEmployee`) that hide the multi-step work (validate → map → resolve dept → save).

### 11. Template Method
`OncePerRequestFilter` defines the request-handling skeleton and calls our `doFilterInternal(...)`. We fill in the step; the framework controls the flow.

## Patterns you could add next (good learning exercises)

### A. Service interface segregation / use-cases
As the app grows, split big services into focused ones (e.g. `EmployeeQueryService` vs `EmployeeCommandService`) — a step toward **CQRS** (Command Query Responsibility Segregation).

### B. Specification Pattern (dynamic queries)
Right now `searchEmployees` is one `@Query`. For many optional filters, Spring Data's **`Specification<T>`** lets you compose query predicates programmatically — cleaner than giant JPQL strings.

### C. Factory Pattern
If creating an `Employee` involved branching logic (e.g. different defaults per role/department), a factory method/class would encapsulate that.

### D. Event-Driven (Observer)
Use Spring's `ApplicationEventPublisher` to publish an `EmployeeCreatedEvent`; listeners react (send a welcome email, write an audit log) without coupling that logic into the service. This is the **Observer pattern**.

### E. Mapper automation with MapStruct
Replace hand-written mappers with MapStruct-generated ones (compile-time, fast, less boilerplate).

### F. Soft Delete
Instead of physically deleting rows, add a `deleted` flag and filter it out. Preserves history/audit.

## How to talk about this in an interview

> "It's a layered Spring Boot service using constructor-based dependency injection. The web layer uses DTOs validated with Bean Validation, the service layer holds business rules and transactions, and data access goes through the repository pattern via Spring Data JPA. Cross-cutting concerns — security (a JWT filter in the Spring Security chain) and error handling (a global `@RestControllerAdvice`) — are centralized. I kept mappers explicit for clarity but would use MapStruct at scale."

That single paragraph signals real backend maturity.
