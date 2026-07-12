# 3. Spring Boot Core Concepts

This is the most important file for "getting" how the project works. Spring does a lot of magic; once you understand the magic, everything clicks.

## Spring vs Spring Boot

- **Spring Framework** is a huge toolkit for building Java apps. Its core feature is the **IoC container** (explained below).
- **Spring Boot** is Spring + sensible defaults + auto-configuration + an embedded server, so you can run a real web app with almost no setup.

## Inversion of Control (IoC) and the "container"

Normally *you* create objects with `new`:
```java
EmployeeRepository repo = new EmployeeRepositoryImpl();
EmployeeService service = new EmployeeServiceImpl(repo);
```
With Spring, you **don't**. Instead, Spring creates and manages these objects for you inside the **IoC container** (also called the *ApplicationContext*). The control of object creation is "inverted" from you to the framework — hence **Inversion of Control**.

Objects managed by Spring are called **beans**.

## Dependency Injection (DI)

DI is *how* IoC works in practice: Spring **injects** the objects (dependencies) a class needs, instead of the class creating them.

Look at `EmployeeServiceImpl`:
```java
@Service
@RequiredArgsConstructor
public class EmployeeServiceImpl implements EmployeeService {
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    // ...
}
```
- `@RequiredArgsConstructor` (Lombok) generates a constructor taking the two `final` fields.
- Spring sees this class needs an `EmployeeRepository` and a `DepartmentRepository`, finds those beans in the container, and passes them in automatically. This is **constructor injection** (the preferred style).

You never write `new EmployeeServiceImpl(...)`. Spring does it and hands the ready-to-use object to whoever needs it (e.g. the controller).

### Why DI is great
- **Loose coupling** — the service depends on the *interface* `EmployeeRepository`, not a concrete class.
- **Testability** — in tests you inject a *mock* repository (see `EmployeeServiceImplTest`).
- **No wiring boilerplate** — Spring assembles the object graph for you.

## How Spring finds beans: component scanning + stereotypes

`@SpringBootApplication` enables **component scanning** of the `com.abhi.employment` package. Spring looks for classes annotated with **stereotype annotations** and registers them as beans:

| Annotation | Put on | Meaning |
|------------|--------|---------|
| `@RestController` | controllers | web endpoint bean |
| `@Service` | service impls | business-logic bean |
| `@Repository` | repositories | data-access bean (also translates DB exceptions) |
| `@Component` | anything | generic bean |
| `@Configuration` | config classes | declares other beans via `@Bean` methods |

`@Repository` is implied for interfaces extending `JpaRepository`, so you don't annotate those.

## Auto-configuration

Because you added `spring-boot-starter-web`, Boot auto-configures an embedded **Tomcat** server, JSON (Jackson) support, etc. Because you added `spring-boot-starter-data-jpa` + the MySQL driver, it auto-configures a **DataSource** (connection pool) and **Hibernate**. You configure the specifics in `application.properties`.

"**Starters**" are curated dependency bundles. `spring-boot-starter-security` pulls in everything needed for security, etc.

## Configuration & externalized properties

`application.properties` holds settings. Notice values like:
```properties
spring.datasource.password=${DB_PASSWORD:}
jwt.secret=${JWT_SECRET:404E...}
```
- `${DB_PASSWORD:}` means "use the `DB_PASSWORD` environment variable; if absent, default to empty".
- This is **externalized configuration** — secrets/config live outside code, so the same build runs in dev/prod with different env vars. Critical for security (no passwords in Git).

You read a property in code with `@Value`:
```java
@Value("${jwt.secret}")
private String jwtSecret;
```
(See `JwtUtils`.)

## Beans defined manually with @Bean

In `SecurityConfig` you'll see methods like:
```java
@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
}
```
This registers a `PasswordEncoder` bean. Now anywhere you inject `PasswordEncoder`, Spring provides this `BCryptPasswordEncoder`. Use `@Bean` when you need to configure objects from libraries you don't own (you can't annotate their classes with `@Service`).

## Bean lifecycle & singletons

By default beans are **singletons**: Spring creates **one** instance and shares it everywhere. That's fine because services/repositories are stateless (they hold no per-request data). This is efficient and thread-safe as long as you don't store mutable request state in fields.

## Lombok (the `@Getter`, `@Builder`, etc.)

Lombok is a library that generates boilerplate at compile time:
- `@Getter`/`@Setter` — getters/setters.
- `@NoArgsConstructor`/`@AllArgsConstructor` — constructors.
- `@Builder` — the builder pattern (`Employee.builder().firstName("x").build()`).
- `@RequiredArgsConstructor` — constructor for `final` fields (used for DI).
- `@Builder.Default` — keeps a field's default value when using the builder (without it, the builder ignores initializers — a subtle bug we fixed).

Lombok keeps entities/DTOs short. The generated code is real Java; your IDE may need the Lombok plugin to "see" it.
