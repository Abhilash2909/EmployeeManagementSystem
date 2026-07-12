# EMS Backend — Learning Guide (Start Here)

> **These notes are for your personal learning only and are excluded from Git** (see `.gitignore` → `docs/learning/`). Edit them freely.

You built this Employee Management System backend, and we just upgraded it from a toy CRUD app into a production-style Spring Boot service. This guide explains **every concept** in the project, from the ground up, assuming you're new to Java backend development.

## How to read this guide

Read in order. Each file builds on the previous one.

| # | File | What you'll learn |
|---|------|-------------------|
| 1 | `01-big-picture.md` | What a backend is, how a request flows through the app |
| 2 | `02-project-structure.md` | Every folder/package and why it exists |
| 3 | `03-spring-boot-core.md` | Spring, Beans, Dependency Injection, IoC, auto-config |
| 4 | `04-the-layers.md` | Controller → Service → Repository → DB, DTOs & Mappers |
| 5 | `05-jpa-and-database.md` | Entities, JPA/Hibernate, relationships, queries |
| 6 | `06-security-and-jwt.md` | Spring Security, the filter chain, JWT, roles |
| 7 | `07-validation-and-errors.md` | Bean Validation, global exception handling |
| 8 | `08-design-patterns.md` | Patterns used here + ones you can add |
| 9 | `09-glossary.md` | Quick definitions of every term/annotation |
| 10 | `10-ai-features.md` | The 3 AI features (local Ollama LLM) explained |

## The 60-second mental model

```
Browser / React app
        │  HTTP request (JSON) + JWT token
        ▼
[ Controller ]   ← receives request, returns response (the "waiter")
        │
        ▼
[ Service ]      ← business logic, rules, transactions (the "chef")
        │
        ▼
[ Repository ]   ← talks to the database (the "pantry clerk")
        │
        ▼
[ MySQL Database ]
```

- **DTOs** are the data shapes you send/receive over HTTP.
- **Entities** are the data shapes stored in the database.
- **Mappers** convert between the two.
- **Spring** wires everything together for you (dependency injection).
- **Spring Security + JWT** guards the doors (who can call what).

## What changed in the upgrade (so you know what to study)

1. Added **JWT authentication** + **role-based access** (`ADMIN`, `MANAGER`, `EMPLOYEE`).
2. Added a **Department** entity and a relationship to **Employee**.
3. Enriched **Employee** with phone, designation, salary, status, joining date, audit timestamps.
4. Added **Bean Validation** and a **global exception handler**.
5. Added **pagination, sorting, search, filtering**.
6. Added **Swagger/OpenAPI** docs, **Docker**, and **tests**.

## Tip while learning

Keep the actual source open next to these notes. Every concept here points to a real file like `@/Users/.../EmployeeController.java`. Reading the explanation and the code together is the fastest way to internalize it.
