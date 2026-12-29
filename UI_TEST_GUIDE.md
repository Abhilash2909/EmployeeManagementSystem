# Worknexus browser test checklist

Use a disposable MySQL database with synthetic employees. Start the backend and frontend using the [setup guide](README.md). Open the app at the configured frontend address (normally `http://localhost:3000`). Use separate browser profiles for admin, manager, and employee so their sessions stay independent.

## Current features

| Area | Try in the UI | Expected result |
|---|---|---|
| Login and session | Open `/employees` signed out. Try a wrong password, then the correct one. Refresh, log out, and reopen the protected URL. | Signed-out visits reach Login. Bad credentials show an error. Refresh keeps a valid session. Logout requires signing in again. |
| Registration | Register an employee, repeat their username or email, then try to sign in before approval. | The first registration awaits approval. The duplicate and pending login show errors. |
| Approvals | As admin, create employee records. Open Accounts, link a pending account as Employee and another as Manager. Reject a third account. If testing a large directory, link a record past the first 100. | Approved users can sign in with their assigned roles. The rejected account cannot sign in. |
| Department CRUD | Create a department, edit its description, and refresh. Try an empty or duplicate name. Assign an employee to it and try deleting it. Clear the assignment and retry. | Valid edits persist. Invalid or conflicting operations show feedback. Deletion succeeds when the department is empty. |
| Employee CRUD | Add an employee, edit their salary to include cents, change their department, then clear it. Try a blank required field, duplicate email, or invalid phone. Cancel an edit. | Saved values survive refresh. Invalid submissions show errors. Cancel preserves the last saved values. |
| Search and pagination | With nine employees, search by name and email, combine department and status filters, and search for a missing name. Clear filters, open page two and delete its only employee. | Filters narrow the results and refresh the count. No matches show an empty state. Deleting the last row returns to a populated page. |
| Roles and privacy | Sign in as manager and employee. Try direct visits to `/accounts`, `/departments`, `/add-employee` and `/ai-insights`. Inspect the directory response in browser DevTools as an employee with a linked record. | Accounts and department management require admin. Managers can manage employees and view insights. Employees have read-only directory access. Another employee’s salary and phone are absent from the response. |
| Disabled account | Keep an employee signed in while admin deletes their linked synthetic employee. Refresh the employee’s directory, then try signing in again. | The existing session loses access and sign-in is denied. |
| AI | With a configured test provider, run AI Search, open HR Assistant and send a question, then generate Insights as manager. Repeat with the key unset. | Configured requests show results appropriate to the role. Unavailable AI shows an error and the directory remains usable. |
| UI failures and layout | Open a missing employee or department edit URL as admin. Simulate an offline directory reload after the app has loaded by blocking the directory request. Restore the connection and retry. On a narrow viewport, open Login, Register, and the employee directory. Navigate with Tab. | Missing records show a message and disable Submit. Failed requests show feedback. Forms and role navigation stay reachable, the active link is highlighted, and the directory table scrolls within its panel. |

## Leave requests and manager decisions

Create and approve a linked Employee and two linked Managers from Accounts. As admin, open **Leave Assignments**, choose the employee and one manager, then select **Save reviewer**. The selector shows each manager's username so you can distinguish people with the same name. Use separate profiles for the employee and each manager. Pick two future weekdays in the same year.

| Try in the UI | Expected result |
|---|---|
| Before assigning the manager, open **My Leave** as the employee. Assign the manager, reload, and submit the two-day request. Open **Leave Reviews** as the assigned manager. | The employee initially sees assignment guidance. After submission, they see Pending and a balance of 20 working days for a new year. The manager sees the pending request. |
| Submit reversed dates, past dates, a weekend-only range, a range overlapping a pending or approved request, or a request larger than the balance. | Each invalid request shows a useful message and leaves the balance and request history intact. |
| Open **Leave Reviews** in two tabs as the assigned manager. Approve in one, then approve the same pending row from the stale tab. Reload **My Leave** for the selected year. | Both manager tabs show Approved. The employee sees 18 working days and a decision date. The retry leaves the balance and decision history unchanged. |
| Reject a separate request. Submit a non-overlapping request and review it with an unrelated manager, an employee, and the requester’s own account. | Rejection preserves the balance. Only the authorized reviewer can decide. An employee can see only their own requests. |
| Open a decision in two tabs. Approve in one and reject in the other. Restore a lost connection and reload after a decision. | Both profiles converge on one saved outcome. A refresh or retry cannot charge leave twice. |
| Reassign the employee to the second manager while a request is pending. Reload both managers' queues and open a prior year's balance as the employee. | The request moves to the new manager's queue. Each year shows its own requests and balance. |
| Delete a synthetic employee after approving one of their leave requests, then reload the manager and employee profiles. | Deletion disables the employee account and removes the request from the manager's queue. The saved decision stays in the database for audit. |

Use the [release plan](Worknexus_PLAN.md) for automated verification. Database rollback and genuinely concurrent approvals need integration tests in addition to browser checks.

## HR Assistant and leave confirmation

Use a linked employee with an assigned reviewing manager. The [demo seed script](LOCAL_SETUP.md#seed-local-demo-data) creates both, together with sample pending and approved requests. Keep separate browser profiles for the employee and manager. Use synthetic data with the [AI provider setup](OPENAI_SETUP.md) or a controlled provider fixture. Choose future weekdays and check the balance for the year of the request.

| Try in the UI | Expected result |
|---|---|
| Open **HR Assistant**. Ask about the workforce, your leave balance for a year, and the leave policy. Open the citation. | The workforce answer uses aggregate data. The balance matches **My Leave** for the same year. The citation opens the versioned Worknexus demo policy. |
| Ask to preview leave using exact dates. Read the preview, then check **My Leave** before confirming. | Dates, days, balance and expiry are shown. The preview creates no pending leave request. |
| Keep **My Leave** open for the selected year, then choose **Confirm leave request** in the assistant. Check **Leave Reviews** as the manager. Simulate losing the confirmation response and retry from the same preview. | The open employee page updates and the manager sees one pending request for the displayed dates. A retry returns the same request ID. |
| In one tab, ask for a leave balance, go back to Login using browser history, and sign in as a different employee. Reopen HR Assistant. | The second account starts with a fresh conversation and can only look up its own balance. |
| Prepare a preview, then approve another request for the same employee and year from the manager profile. Try confirming the first preview. Repeat with an expired preview. | A stale balance or expired preview produces an error and asks for a new preview. |
| Simulate an unavailable provider. Send a chat message, then use **My leave balance**, **Leave policy**, and **Choose leave dates**. Preview and confirm dates manually. | Chat shows an error. The direct actions still read Worknexus data and submit the explicitly confirmed request. |
| With a controlled provider, return malformed assistant output, an invalid employee status, or inverted salary bounds. Try an employee salary search. | Malformed assistant output creates no request. Invalid filters produce an error with no result set. Employee salary filtering stays forbidden. |

For access and retry verification, use separate authenticated requests. A second user gets 404 when confirming someone else's preview. After a successful confirmation, sending its ID again as the owner returns the original request.
