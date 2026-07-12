# 4. The Layers: Controller → Service → Repository

This is the heart of the architecture. We'll walk each layer using real code, then explain DTOs and Mappers.

## Layer 1: Controller (the web/HTTP layer)

File: `controller/EmployeeController.java`

```java
@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {
    private final EmployeeService employeeService;

    @PostMapping
    public ResponseEntity<EmployeeDto> createEmployee(@Valid @RequestBody EmployeeDto dto) {
        EmployeeDto saved = employeeService.createEmployee(dto);
        return new ResponseEntity<>(saved, HttpStatus.CREATED);
    }
}
```

Key annotations:
- `@RestController` = `@Controller` + `@ResponseBody`. Means "this class handles HTTP and returns data (JSON), not HTML pages".
- `@RequestMapping("/api/employees")` — base URL for all methods here.
- `@PostMapping`, `@GetMapping`, `@PutMapping`, `@DeleteMapping` — map HTTP verbs to methods.
- `@RequestBody` — "parse the JSON request body into this `EmployeeDto`".
- `@PathVariable` — pull a value from the URL, e.g. `/api/employees/5` → `id = 5`.
- `@RequestParam` — read query string params, e.g. `?pageNo=0&keyword=john`.
- `@Valid` — trigger Bean Validation on the incoming DTO (see file 7).

Return type `ResponseEntity<T>` lets you control both the **body** and the **status code/headers**.

**Rule of thumb:** controllers should not contain business logic. They translate HTTP ↔ method calls.

## Layer 2: Service (the business-logic layer)

Interface `service/EmployeeService.java` declares operations; `service/impl/EmployeeServiceImpl.java` implements them.

```java
@Service
@RequiredArgsConstructor
public class EmployeeServiceImpl implements EmployeeService {
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;

    @Override
    public EmployeeDto createEmployee(EmployeeDto dto) {
        if (employeeRepository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException("Employee already exists with email: " + dto.getEmail());
        }
        Employee employee = EmployeeMapper.mapToEmployee(dto);
        if (dto.getDepartmentId() != null) {
            employee.setDepartment(resolveDepartment(dto.getDepartmentId()));
        }
        Employee saved = employeeRepository.save(employee);
        return EmployeeMapper.mapToEmployeeDto(saved);
    }
}
```

This is where the **rules** live:
- uniqueness check (no duplicate email),
- converting DTO → entity,
- resolving relationships (look up the Department),
- deciding what to return.

### @Transactional
You'll see `@Transactional(readOnly = true)` on read methods and transactional behavior on writes. A **transaction** is an all-or-nothing unit of DB work: if anything throws, all changes roll back. `readOnly = true` is an optimization hint for queries. This guarantees data consistency (e.g. you never half-save an employee).

## Layer 3: Repository (the data-access layer)

File: `repository/EmployeeRepository.java`
```java
public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    Optional<Employee> findByEmail(String email);
    boolean existsByEmail(String email);
    Page<Employee> findByDepartmentId(Long departmentId, Pageable pageable);

    @Query("SELECT e FROM Employee e WHERE ...")
    Page<Employee> searchEmployees(...);
}
```

Magic to understand:
- Extending `JpaRepository<Employee, Long>` gives you CRUD methods for free (`save`, `findById`, `findAll`, `delete`, `count`, ...). `Employee` is the entity type, `Long` is the id type.
- **Derived query methods**: Spring parses the method *name* and writes the SQL for you. `findByEmail` → `WHERE email = ?`. `existsByEmail` → `SELECT COUNT... > 0`. `findByDepartmentId` → `WHERE department_id = ?`.
- **`@Query`**: when a query is too complex for a method name, you write **JPQL** (Java Persistence Query Language — like SQL but over entities/fields, not tables/columns). Our `searchEmployees` uses `@Param` placeholders for keyword/department/status filters.
- `Optional<Employee>` means "maybe an employee, maybe nothing" — forces you to handle the not-found case instead of risking a `NullPointerException`.

You never write a class that *implements* this interface — Spring Data generates it at runtime.

## DTOs vs Entities (why both?)

- **Entity** (`Employee`) = how data is stored (tables, columns, relationships). Managed by JPA/Hibernate.
- **DTO** (`EmployeeDto`) = how data is exchanged over the API (JSON in/out).

Benefits of keeping them separate:
1. **Security** — never expose sensitive entity fields (e.g. a `User`'s password) in API responses.
2. **Stability** — you can refactor your tables without breaking API clients.
3. **Shaping** — DTOs can flatten/derive data. E.g. `EmployeeDto` has `departmentId` and `departmentName` (flattened from the related `Department` entity).
4. **Validation** — validation annotations live on the DTO (the input boundary).

## Mappers (the converters)

File: `mapper/EmployeeMapper.java`
```java
public static EmployeeDto mapToEmployeeDto(Employee e) {
    return EmployeeDto.builder()
        .id(e.getId())
        .firstName(e.getFirstName())
        .departmentId(e.getDepartment() != null ? e.getDepartment().getId() : null)
        .departmentName(e.getDepartment() != null ? e.getDepartment().getName() : null)
        // ...
        .build();
}
```
A mapper centralizes the tedious field-by-field conversion. Note the **null-safety** when reading the related department (an employee may have no department).

> In bigger projects this is often automated with **MapStruct** (generates mappers at compile time). We kept it hand-written here so the logic is visible and easy to follow.

## The full call chain (create employee)

```
EmployeeController.createEmployee(dto)        // HTTP, @Valid
  └─ employeeService.createEmployee(dto)       // rules, mapping, transaction
       ├─ employeeRepository.existsByEmail(..)  // SQL SELECT
       ├─ EmployeeMapper.mapToEmployee(dto)     // DTO -> entity
       ├─ departmentRepository.findById(..)     // SQL SELECT (resolve dept)
       └─ employeeRepository.save(entity)       // SQL INSERT
  ◄─ returns EmployeeDto (mapped from saved entity)
ResponseEntity(dto, 201 CREATED)               // JSON response
```

Each arrow crosses exactly one layer boundary. That discipline is what keeps the code maintainable.
