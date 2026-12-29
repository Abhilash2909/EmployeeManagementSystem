# Worknexus milestone features

This map follows the six milestones in the [release plan](Worknexus_PLAN.md). See that plan for verification results and the [UI test guide](UI_TEST_GUIDE.md) for browser steps.

## 1. Account setup and baseline

- Give new registrations the Employee role on the server and remove privileged role selection from signup.
- Require a configured JWT signing key. Provision the initial admin only when a bootstrap password is supplied.
- Verify registration, login, and forbidden writes. Fix the initial frontend lint errors and verify the production build.

## 2. Private directory

- Require admin approval for new accounts. Let admins reject requests or approve and link them to an employee with the Employee or Manager role.
- Enforce salary and phone visibility in directory lists, employee details, and AI search. Admins and managers can see these fields, and employees can see their own. Restrict sorting and AI filtering by hidden fields.
- Disable the linked account when its employee is deleted. Reject expired or invalid sessions and restrict browser requests to configured origins.
- Exercise access with two unrelated employees and a manager, including duplicate signup and disabled accounts. Export remains a future idea. Apply the same visibility rules if it is added.

## 3. MySQL and API integrity

- Move to Java 21. Manage the MySQL schema with Flyway and use Hibernate to validate it at startup.
- Rehearse backup and restore with disposable data. Verify migrations against an empty MySQL database and a populated legacy copy.
- Verify unique employee emails, department references, deletion protection for departments with employees, rollback, and concurrent changes. Testcontainers was proposed in the original plan. See the [migration runbook](Worknexus_backend/docs/database-migrations.md) for the actual test setup.
- Standardize API errors and show clear messages and field errors in React.

## 4. Working demo

- Run the full stack from a clean copy. Verify the browser workflow for login, department and employee CRUD, filtering, and pagination.
- Cover refresh, empty states, failed requests, and denied operations.
- Run lint, builds, and tests in CI. Record query counts and 95th-percentile response times on a fixed dataset before changing indexes.

## 5. Leave requests

- Give each employee 20 days per calendar year. Count Monday through Friday and require every request to stay within one calendar year.
- Let employees view their balance and submit and track their own requests. Validate date ranges and available balance. Pending and approved requests block overlapping dates.
- Let admins assign each employee a reviewing manager. Only the assigned manager can approve or reject a request, and nobody can decide their own request.
- Save the decision, audit record, and any balance deduction in one transaction. Approval deducts the requested days once, and rejection preserves the balance.
- Verify the employee and manager browser flows, retry behavior, concurrency, and rollback without an AI dependency.

## 6. Integrated assistant

- Extend the OpenAI Responses integration with read-only leave balance lookup and answers that cite a policy source. Enforce employee and manager permissions in the backend.
- Add a leave request preview and an explicit confirmation tied to the signed-in user and the exact request being confirmed.
- Verify replays, unauthorized access, stale balances, and model outages. Evaluate outbox synchronization if policy retrieval needs a search index.

The integrated assistant uses a single versioned demo policy source. See the [Milestone 6 verification results](Worknexus_PLAN.md#milestone-6-integrated-assistant) and the [assistant browser checklist](UI_TEST_GUIDE.md#hr-assistant-and-leave-confirmation).

## Separate proposals

OpenID Connect SSO can be added alongside password login as a separate feature. See the [historical enhancement roadmap](docs/archive/ENHANCEMENT_ROADMAP.md) for other ideas outside the six milestones.
