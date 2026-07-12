# 5. JPA, Hibernate & the Database

## The problem JPA solves

Your data lives in **relational tables** (rows & columns). Your code uses **Java objects**. Converting between the two by hand (writing SQL, reading result sets, setting fields) is tedious and error-prone. This mismatch is called the **object-relational impedance mismatch**.

- **JPA** (Jakarta Persistence API) is the *specification* (a set of interfaces/annotations) for **ORM** — Object-Relational Mapping.
- **Hibernate** is the most popular *implementation* of JPA. Spring Boot uses it by default.
- **Spring Data JPA** sits on top, giving you repositories so you write even less code.

So: *Spring Data JPA → JPA → Hibernate → JDBC → MySQL.*

## Entities = tables

File: `entity/Employee.java`
```java
@Entity
@Table(name = "employees")
public class Employee {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "first_name", nullable = false, length = 50)
    private String firstName;

    @Column(name = "email_id", nullable = false, unique = true, length = 100)
    private String email;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private EmployeeStatus status = EmployeeStatus.ACTIVE;
    // ...
}
```

Annotation glossary:
- `@Entity` — "this class maps to a DB table".
- `@Table(name="employees")` — the table name (defaults to the class name otherwise).
- `@Id` — the primary key.
- `@GeneratedValue(strategy = IDENTITY)` — the DB auto-generates the id (MySQL `AUTO_INCREMENT`).
- `@Column(...)` — column settings: `nullable`, `unique`, `length`, custom `name`.
- `@Enumerated(EnumType.STRING)` — store the enum as its text (`"ACTIVE"`) rather than a number. Strings are safer: reordering enum values won't corrupt data.

## Relationships

An employee belongs to a department; a department has many employees. That's a **one-to-many / many-to-one** relationship.

In `Employee`:
```java
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "department_id")
private Department department;
```
- `@ManyToOne` — many employees → one department.
- `@JoinColumn(name = "department_id")` — the foreign-key column in the `employees` table.
- `fetch = LAZY` — don't load the department from the DB until you actually access it (performance: avoids loading data you don't need).

In `Department` (the other side):
```java
@OneToMany(mappedBy = "department", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
@Builder.Default
private List<Employee> employees = new ArrayList<>();
```
- `@OneToMany(mappedBy = "department")` — "the `department` field in `Employee` owns this relationship". `mappedBy` prevents a duplicate join table.
- `cascade = CascadeType.ALL` — operations on a department cascade to its employees.

> **LAZY loading caveat:** if you access `employee.getDepartment().getName()` outside a transaction/session, you can hit a `LazyInitializationException`. We avoid this by mapping to DTOs *inside* the transactional service methods, and by reading the department name there.

## Audit timestamps

```java
@CreationTimestamp
@Column(name = "created_at", updatable = false)
private LocalDateTime createdAt;

@UpdateTimestamp
@Column(name = "updated_at")
private LocalDateTime updatedAt;
```
Hibernate sets `createdAt` once on insert and bumps `updatedAt` on every update. Free audit trail.

## Repositories recap (where queries happen)

- Inherited CRUD: `save`, `findById`, `findAll`, `delete`...
- Derived queries: `findByEmail`, `existsByEmail`, `findByDepartmentId`...
- Custom JPQL via `@Query` for the multi-filter `searchEmployees`.

### JPQL vs SQL
JPQL queries **entities and fields**, not tables and columns:
```sql
SELECT e FROM Employee e WHERE e.department.id = :departmentId
```
Here `Employee` is the class, `e.department.id` navigates the object graph. Hibernate translates this to real SQL against the `employees`/`departments` tables.

## Pagination & sorting

Listing all rows is dangerous at scale. We page the data:
```java
Pageable pageable = PageRequest.of(pageNo, pageSize, Sort.by(sortBy).ascending());
Page<Employee> page = employeeRepository.searchEmployees(keyword, deptId, status, pageable);
```
- `Pageable` describes *which page*, *how big*, and *sort order*.
- `Page<T>` returns the slice **plus** metadata: total elements, total pages, whether it's the last page.
- We copy that into our own `PagedResponseDto<EmployeeDto>` so the API response is clean and decoupled from Spring's `Page` type.

## Schema management: ddl-auto

```properties
spring.jpa.hibernate.ddl-auto=update
```
- `update` — Hibernate looks at your entities and alters the DB schema to match on startup. Convenient in development.
- **In production**, prefer `validate` (just check) and manage schema changes with migration tools like **Flyway** or **Liquibase** (versioned SQL scripts). `update` can do surprising things and never deletes columns.

## Connection pooling
Spring Boot configures **HikariCP** (a fast connection pool) automatically. Opening DB connections is expensive, so the pool keeps a set of reusable connections. You saw `HikariPool-1 - Start completed` in the test logs.
