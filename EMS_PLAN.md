# EMS 2.0 • Build plan

Start from EmployeeManagementSystem-main.zip. Keep Java 17, Spring Boot 3.3.1, React 18, Vite and MySQL for the first release. A database or Java upgrade deserves its own compatibility tests. Use synthetic employees throughout.

## What exists

| Area | Present in source | What still needs proof |
|---|---|---|
| Accounts | JWT, BCrypt, three roles, React route guards | Registration privileges, API denials, token expiry and account lifecycle |
| Directory | Employee and department CRUD, DTOs, validation, pagination and search | MySQL constraints, deletion rules, concurrent edits and visibility of sensitive fields |
| AI | OpenAI search, chat and insights with React components | Authorization, grounding, privacy and degraded operation without OpenAI |
| Delivery | Maven wrapper, H2 tests, Docker Compose, OpenAPI and GitHub Actions | Reproducible clean install, browser flows, database upgrades and restore |

## Build order and acceptance tests

1. **Account setup and baseline.** Assign employee access on the server. Remove privileged role selection, shared admin credentials and the fallback JWT key. Test signup, login and forbidden writes. Fix the six initial lint errors and check the production bundle.
2. **Private directory.** Decide who can join before any public deployment. Default to invite-only or administrator approval. Map accounts to employees. Specify which fields each role can see in lists, detail, exports and AI responses. Verify with two unrelated employee accounts and a manager. Test expired JWTs, disabled users, duplicate signup and allowed origins.
3. **MySQL and API integrity.** Back up a disposable copy and test restore. Baseline Flyway against empty and populated MySQL 8 databases before replacing Hibernate update with validate. Use Testcontainers to verify unique email, invalid departments, deletion with assigned employees, rollback and concurrent updates. Standardize error bodies with matching React feedback.
4. **Working demo.** Start the full stack from a clean clone. Verify login, create department, add employee, edit, filter, paginate and delete in a browser. Check refresh, empty states, failures and denied operations. Run lint, build and tests in CI. Record query counts and p95 latency on a fixed dataset before changing indexes.
5. **Leave requests.** Add employee balances, date validation, overlap checks and manager decisions. Use a transaction and an audit record. Verify a repeated approval never deducts twice. Demo the entire flow without AI.
6. **Integrated assistant.** Extend the OpenAI Responses integration. Start with read-only balance lookup and cited policy answers. Enforce permissions in services. Add a leave preview and explicit confirmation bound to the user and exact request. Test replay, unauthorized access, stale balances and model outages. Add outbox synchronization only if policy retrieval requires an index.

Move on to ResearchFlow after the EMS demo and checks are reproducible. Keep a short demo, test report and measured results for interviews.

## Running milestone 1 locally

Use a fresh MySQL 8 database named ems with synthetic records. Never point this version at real HR data. New accounts wait for admin approval. All approved roles can read directory records, but salary and phone are limited to admins, managers and the employee they belong to.

1. Install JDK 17 and Node.js with npm. Open a terminal in EMS_backend. Copy .env.example to .env, or set the same variables in your IDE. Set DB_URL, DB_USERNAME and DB_PASSWORD. For root Docker Compose, use the root .env instead.
2. Generate a private Base64 JWT_SECRET with `openssl rand -base64 32`. On Windows PowerShell you can use the commands below. Put only the resulting value in .env. Never commit this file.
3. For a new local admin, set EMS_ADMIN_PASSWORD to a unique password (12 or more characters, up to 72 UTF-8 bytes) before the first run. Leave it blank to skip provisioning. A previously created admin is never overwritten. On an existing installation, review privileged accounts, change old default credentials separately and rotate the JWT key. Key rotation invalidates old sessions.
4. Run `./mvnw clean test` then `./mvnw spring-boot:run` from EMS_backend. In Windows PowerShell use `.\mvnw.cmd` instead of `./mvnw`. The wrapper fails when the Windows user folder contains a space; use an installed `mvn` there. After admin creation, remove EMS_ADMIN_PASSWORD and restart. Keep JWT_SECRET unchanged.
5. In EMS_frontend run `npm ci`, `npm run lint`, `npm run build` and `npm run dev`. Follow Vite's local URL. Sign in as admin and create an employee. Register an account, approve it on the Accounts page and log in with it. Verify it cannot create a department or see another employee's salary. OpenAI is optional for these checks.

### Windows PowerShell key generation

```powershell
$key = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($key)
$rng.Dispose()
[Convert]::ToBase64String($key)
```

### Changes in this copy

- Source snapshot matches GitHub main at 3942fa2afaacd05350b075b33cc0a3ec39f88406. No remote write.
- Signup ignores the legacy role field and always persists ROLE_EMPLOYEE. The UI no longer offers elevated roles. Existing accounts are unchanged.
- Startup requires a signing key. Admin creation is opt-in and no longer logs passwords. The SQL sample only seeds business data.
- Invalid credentials return 401. Disabled and deleted users cannot authenticate using an old JWT. The server rejects invalid token signatures.
- React lint is part of CI. AccountAccessTest exercises HTTP requests through the Spring security filters and H2.

## Milestone 1 verification

- JDK 17 and Maven 3.9.7. The backend package built successfully. Tests use an isolated H2 database in MySQL compatibility mode. The test configuration uses the Mockito subclass mock maker to avoid requiring the JVM to attach an agent dynamically.
- React production build and ESLint passed. CI now checks both.
- Next blocking privacy issue for real data — SecurityConfig permits employee directory reads and EmployeeMapper includes salary in EmployeeDto. Verify field visibility across every endpoint before sharing data. A hidden React column alone is insufficient.
- Still to verify separately — real MySQL 8, Docker Compose, OpenAI responses, manager flows, full browser CRUD and deployment.
- Final backend suite passed 19 tests, including 5 account checks. Zero failures, errors or skipped tests.
- Chromium with the built React app and temporary H2 backend passed registration, employee login, admin login and empty directory loading. Both directory GETs returned 200 for both users.

## Milestone 2: private directory

- Signup creates a disabled, pending account. An admin approves it as employee or manager and links it to one employee record, or rejects it.
- Accounts created before this change stay active but unlinked. Link them on the Accounts page so their owners can see their own salary and phone.
- Deleting an employee disables the linked account. A department with employees cannot be deleted.
- Salary and phone are hidden by the server in directory lists, detail and AI search. Employees cannot sort or AI-filter by them. There are no exports.
- Browser access is limited to CORS_ALLOWED_ORIGINS, default http://localhost:3000.
- 39 backend tests, frontend lint and build passed. An HTTP run on MySQL 8.0.37 upgraded a database created by the previous version and covered approval, visibility, origins, department deletion and account disabling. The new screens have not been tried in a browser.
- Still open before real use: per-user AI limits and Flyway migrations (milestone 3).

## Hosted AI update

For setup and verification see [the OpenAI guide](OPENAI_SETUP.md). The full source includes the account changes and the OpenAI migration. The incremental patch applies to Milestone 1 only. No local model server is required.

Before enabling paid AI beyond your own machine, restrict account creation and add per-user limits. Verify that every role can access only appropriate employee records, including natural-language search results.
