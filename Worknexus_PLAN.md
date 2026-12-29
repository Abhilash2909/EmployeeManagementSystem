# Worknexus release plan

Start from EmployeeManagementSystem-main.zip. Use Java 21 from Milestone 3, Spring Boot 3.3.1, React 18, Vite and MySQL for the first release. A database or Java upgrade deserves its own compatibility tests. Use synthetic employees throughout.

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

Move on to ResearchFlow after the Worknexus demo and checks are reproducible. Keep a short demo, test report and measured results for interviews.

## Running the demo locally

Use a fresh MySQL 8 database with synthetic records. The [local demo setup](LOCAL_SETUP.md#seed-local-demo-data) uses `worknexus_dev`. Never point this version at real HR data. New accounts wait for admin approval. All approved roles can read directory records, but salary and phone are limited to admins, managers and the employee they belong to.

1. Install JDK 21 and Node.js with npm. Open a terminal in Worknexus_backend. Copy .env.example to .env, or set the same variables in your IDE. Set DB_URL, DB_USERNAME and DB_PASSWORD. For root Docker Compose, use the root .env instead.
2. Generate a private Base64 JWT_SECRET with `openssl rand -base64 32`. On Windows PowerShell you can use the commands below. Put only the resulting value in .env. Never commit this file.
3. For a new local admin, set WORKNEXUS_ADMIN_PASSWORD to a unique password (12 or more characters, up to 72 UTF-8 bytes) before the first run. Leave it blank to skip provisioning. A previously created admin is never overwritten. On an existing installation, review privileged accounts, change old default credentials separately and rotate the JWT key. Key rotation invalidates old sessions.
4. Run `./mvnw clean test` then `./mvnw spring-boot:run` from Worknexus_backend. In Windows PowerShell use `.\mvnw.cmd` instead of `./mvnw`. The wrapper fails when the Windows user folder contains a space; use an installed `mvn` there. After admin creation, remove WORKNEXUS_ADMIN_PASSWORD and restart. Keep JWT_SECRET unchanged.
5. In Worknexus_frontend run `npm ci`, `npm run lint`, `npm run build` and `npm run dev`. Follow Vite's local URL. Sign in as admin and create an employee. Register an account, approve it on the Accounts page and log in with it. Verify it cannot create a department or see another employee's salary. Hosted AI is optional for these checks.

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
- Browser access is limited to WORKNEXUS_CORS_ALLOWED_ORIGINS, default http://localhost:3000.
- 39 backend tests, frontend lint and build passed. An HTTP run on MySQL 8.0.37 upgraded a database created by the previous version and covered approval, visibility, origins, department deletion and account disabling. The new screens have not been tried in a browser.
- Still open before real use: per-user AI limits and a rehearsal using an authorized real backup.

## Hosted AI update

For setup and verification see [the AI provider guide](OPENAI_SETUP.md). The branch already includes the account changes and the OpenAI migration. No local model server is required.

Before enabling paid AI beyond your own machine, restrict account creation and add per-user limits. Verify that every role can access only appropriate employee records, including natural-language search results.

## Milestone 3 ? MySQL migrations and API errors

- Java 21 and `mvn clean verify` passed 44 backend tests with no skips, including empty and restored synthetic MySQL 8 schemas.
- The restore preserved the enabled legacy account, employee record, salary and department link. The fresh schema enforces unique email and restrictive department foreign keys.
- Frontend lint and build passed. GitHub Actions is configured to reproduce the synthetic rehearsal.
- See [the migration runbook](Worknexus_backend/docs/database-migrations.md) for baseline selection and rollback.

## Milestone 4 working demo

Use the [local setup](README.md) with an empty MySQL 8 schema and synthetic records. Run frontend lint and build and backend `mvn clean verify`. GitHub Actions includes pushes to `ems-2.0` and pull requests targeting it.

1. Open a protected page while signed out. Check invalid credentials and then sign in as admin.
2. Check the empty lists. Create and edit a department, then create an employee assigned to it. Edit the employee, enter a salary with cents, and refresh.
3. Create eight more employees. Filter by keyword, department and status. Delete the only result on the second page and verify the first page reappears.
4. Try a duplicate employee email and deletion of a department with assigned employees. Open missing employee and department edit URLs. Confirm the error is visible and save is disabled on an edit form whose record failed to load.
5. Register a user and verify login is denied until an admin approves the account and links it to an employee. Check that the approved employee can read the directory and is denied access to admin routes. Check that an invalid session returns to login.
6. Delete the linked employee and then the department. Verify the linked account can no longer sign in. At a narrow mobile width, check that navigation remains reachable.

### Verification

- The production React build and Java 21 application passed the Chromium demo against disposable MySQL 8.0.37. The run also covered cleared department assignments, a lost directory request, missing edit records, and AI Search and Insights without an API key. No uncaught browser exceptions or unexpected 5xx responses were observed.
- The clean dependency install, frontend lint, and production build passed. Backend verification passed 43 regular tests and packaging. Both disposable MySQL migration tests passed in a separate run.
- A separate Chromium check approved an account linked to an employee beyond the first 100 records.
- Hosted GitHub Actions, Docker Compose, and live OpenAI responses were outside this local verification.

### Directory baseline

MySQL 8.0.37 and Java 21.0.1 on localhost, with 1,000 synthetic employees evenly distributed across 20 departments. Each authenticated endpoint had 20 warm-up requests and 100 sequential measured requests. SELECT counts include the authentication lookup. The 95th-percentile latency (p95) includes the time to read the response body. Other builds were active on the workstation.

| Request | SELECTs per request | p95 |
|---|---:|---:|
| Departments | 22 | 247.14 ms |
| Employees, first page of 10 | 13 | 159.29 ms |
| Employees, middle page of 10 | 13 | 140.63 ms |
| Employees, keyword, department and status filter | 4 | 31.82 ms |
| Employees, first page of 50 | 23 | 95.01 ms |
| Employee detail | 3 | 36.33 ms |

The department list runs a separate SELECT per department to compute employee counts.

## Milestone 5 leave requests

- Admins assign a linked manager to each employee. Employees and managers can submit their own requests and view their own balance and history. The assigned manager can approve or reject an employee's request.
- The demo grants 20 working days each year. Requests must be within one calendar year and include at least one weekday. Pending and approved requests block overlapping dates. Approval rechecks available days.
- The backend serializes writes for the same employee. A decision, its audit record and any deduction commit together. Repeating the same decision returns the saved result. A conflicting second decision returns an error.
- See the [UI testing guide](UI_TEST_GUIDE.md#leave-requests-and-manager-decisions), [leave API](Worknexus_backend/README.md#leave), and [milestone feature map](MILESTONE_FEATURES.md).
- Chromium passed on the production frontend with Java 21 and disposable MySQL 8. It covered reviewer assignment and reassignment between managers with the same name, submission, date and overlap validation, approval, rejection, stale retries, lost connection recovery, role isolation, balance persistence, and employee deletion after approval. No uncaught browser exceptions or unexpected server errors were observed.
- Frontend lint and build passed. Maven verified 49 tests, including MySQL migrations, concurrent approval, balance recheck, rollback after an audit insert failed, and audit retention after employee deletion.

## Milestone 6 integrated assistant

- The HR Assistant reads the caller's own leave balance from Worknexus and cites a versioned demo leave policy. Natural-language requests can prepare a ten-minute preview. Only an explicit user confirmation submits the stored dates.
- V4 binds each preview to the current account and employee. Confirmation rechecks the balance, dates, reviewer and overlaps. A retry returns the saved request. Direct leave actions work during provider outages.
- AI Search validates the model JSON shape, field types, normalized status and salary bounds before running the query. Backend salary authorization still applies.
- Chromium passed with the production React build, disposable MySQL, and a controlled Responses API fixture. It covered policy citations, approval, replay after a lost response, cross-account denial, stale balances, malformed output, provider outage, search validation, immediate refresh of an open My Leave page, and chat isolation during an account switch. No uncaught browser errors or unexpected server errors were observed.
- Maven verified 74 tests, including MySQL migrations and concurrent confirmation. Frontend lint and build passed. Live OpenAI and hosted CI remain unverified.
- See the [UI testing guide](UI_TEST_GUIDE.md#hr-assistant-and-leave-confirmation) and [AI provider setup](OPENAI_SETUP.md).

### Groq provider verification

Worknexus defaults to Groq through the Responses API. The local setup uses the configured Groq credential and model. The backend continues to validate filter and assistant output, enforce authorization, and require explicit leave confirmation.

Chromium passed live AI Search, balance lookup, cited policy, leave preview and confirmation, and manager Insights using Groq's `openai/gpt-oss-20b` with synthetic records in disposable MySQL. The employee balance dropped from 20 to 18 after manager approval. All 77 backend tests passed, along with frontend lint and build. See the [AI provider setup](OPENAI_SETUP.md).

### Local Worknexus setup and demo verification

- Worknexus settings use the `WORKNEXUS_*` names. Legacy environment aliases still resolve, and the frontend migrates old browser session keys on the same origin. See [local configuration](LOCAL_SETUP.md#2-configure-spring-boot).
- The local demo backend runs on port 8081 with MySQL schema `worknexus_dev` at Flyway V4. The demo script creates three departments, eight linked logins (including two managers), six reviewer assignments, and three leave requests. A second run completed without creating duplicates. See [demo data setup](LOCAL_SETUP.md#seed-local-demo-data).
- The backend restarted with Groq selected. A live AI Search returned the four demo Engineering employee records. The latest local backend verification passed 79 tests and skipped the two opt-in MySQL migration tests. Frontend lint and production build passed during the cleanup.
- Historical codebase, roadmap, and GitHub setup guides are in the [documentation archive](docs/archive/).
