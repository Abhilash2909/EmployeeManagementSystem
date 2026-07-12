# 9. Glossary & Annotation Quick-Reference

A fast lookup for every term and annotation in the project.

## Core concepts

| Term | Meaning |
|------|---------|
| **Bean** | An object created and managed by Spring's IoC container. |
| **IoC container / ApplicationContext** | Spring's registry that creates, wires, and manages beans. |
| **Dependency Injection (DI)** | Spring supplies a class's dependencies (usually via constructor). |
| **Component scanning** | Spring auto-discovers annotated classes as beans. |
| **Auto-configuration** | Spring Boot sets up sensible defaults based on dependencies present. |
| **Starter** | A curated dependency bundle (e.g. `spring-boot-starter-web`). |
| **ORM** | Object-Relational Mapping: map Java objects ↔ DB tables. |
| **JPA** | The Jakarta Persistence specification (interfaces/annotations). |
| **Hibernate** | The JPA implementation Spring Boot uses. |
| **JPQL** | Query language over entities/fields (vs SQL over tables/columns). |
| **DTO** | Data Transfer Object — API request/response shape. |
| **Entity** | A class mapped to a DB table. |
| **Transaction** | All-or-nothing unit of DB work; rolls back on error. |
| **JWT** | JSON Web Token — signed, stateless auth token. |
| **Authentication** | Verifying *who* you are. |
| **Authorization** | Verifying *what* you may do (roles). |
| **Stateless** | Server keeps no session; the token carries identity. |
| **CORS** | Browser rule controlling cross-origin requests. |
| **DAO / Repository** | The data-access abstraction. |

## Spring stereotype & web annotations

| Annotation | Where | Purpose |
|------------|-------|---------|
| `@SpringBootApplication` | main class | enables scanning + autoconfig + boot |
| `@RestController` | controllers | REST endpoint bean returning JSON |
| `@RequestMapping` | class/method | base path / route |
| `@GetMapping` `@PostMapping` `@PutMapping` `@DeleteMapping` | methods | map HTTP verbs |
| `@RequestBody` | param | parse JSON body into object |
| `@PathVariable` | param | read a URL path segment |
| `@RequestParam` | param | read a query-string param |
| `@Valid` | param | trigger Bean Validation |
| `@Service` | service impl | business-logic bean |
| `@Repository` | repo (implied for JpaRepository) | data-access bean |
| `@Component` | any | generic bean |
| `@Configuration` | config class | declares `@Bean` methods |
| `@Bean` | method | register the returned object as a bean |
| `@Value("${prop}")` | field | inject a config property |

## JPA / persistence annotations

| Annotation | Purpose |
|------------|---------|
| `@Entity` | maps class to a table |
| `@Table(name)` | table name |
| `@Id` | primary key |
| `@GeneratedValue(strategy=IDENTITY)` | DB auto-generates the id |
| `@Column(name,nullable,unique,length)` | column settings |
| `@Enumerated(EnumType.STRING)` | store enum as text |
| `@ManyToOne` / `@OneToMany` | relationships |
| `@JoinColumn(name)` | foreign-key column |
| `mappedBy` | the field that owns a bidirectional relationship |
| `fetch = LAZY/EAGER` | when related data is loaded |
| `cascade` | propagate operations to related entities |
| `@CreationTimestamp` / `@UpdateTimestamp` | auto audit times |
| `@Query` / `@Param` | custom JPQL with named params |

## Validation annotations

`@NotNull`, `@NotBlank`, `@NotEmpty`, `@Size`, `@Email`, `@Pattern`, `@Min`, `@Max`, `@DecimalMin`, `@DecimalMax` — see file 7.

## Security annotations / types

| Item | Purpose |
|------|---------|
| `@EnableWebSecurity` | turn on Spring Security config |
| `@EnableMethodSecurity` | allow `@PreAuthorize` etc. |
| `SecurityFilterChain` | bean defining the request rules |
| `UserDetails` | interface Spring uses to represent a user |
| `UserDetailsService` | loads a user by username |
| `PasswordEncoder` / `BCryptPasswordEncoder` | hash & verify passwords |
| `OncePerRequestFilter` | base class for a per-request filter |
| `SecurityContextHolder` | holds the current request's auth |
| `GrantedAuthority` | a permission/role string (`ROLE_ADMIN`) |
| `AuthenticationManager` | runs the authentication process |

## Lombok annotations

| Annotation | Generates |
|------------|-----------|
| `@Getter` / `@Setter` | accessors |
| `@NoArgsConstructor` / `@AllArgsConstructor` | constructors |
| `@RequiredArgsConstructor` | constructor for `final` fields (DI) |
| `@Builder` | builder pattern |
| `@Builder.Default` | keep field default when using builder |

## Error/exception handling

| Item | Purpose |
|------|---------|
| `@RestControllerAdvice` | global exception handling for all controllers |
| `@ExceptionHandler(X.class)` | handle exception type X |
| `ResponseEntity<T>` | body + status + headers |
| `HttpStatus` | enum of HTTP status codes |

## Quick "where do I look?" map

- **A URL isn't working** → start in the matching `*Controller`, then its `*Service`.
- **A rule/validation issue** → DTO annotations + `GlobalExceptionHandler`.
- **A 401/403** → `SecurityConfig` rules + `JwtAuthenticationFilter`.
- **A DB/query question** → the `*Repository` + the `@Entity`.
- **App won't start / config** → `application.properties` + `pom.xml`.
