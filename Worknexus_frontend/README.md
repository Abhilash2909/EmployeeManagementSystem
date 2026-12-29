# Worknexus frontend

Worknexus uses React for its frontend. It uses a secured Spring Boot REST API for sign-in, employee and department management, leave, and AI tools. The workspace shows navigation and actions for the signed-in role.

## Features

- **JWT auth flow** — login & registration; token stored in `localStorage` and attached to every request
- **Role-based UI** — `ADMIN`, `MANAGER`, `EMPLOYEE` see different actions/nav
- **Protected routes** — unauthenticated users are redirected to `/login`; auto-logout on `401`
- **Employee management** — rich form (phone, designation, salary, status, joining date, department)
- **Department management** — admin-only CRUD
- **Search, filter & pagination** — on the employee list (keyword, department, status)
- **Server-side validation surfacing** — backend field errors shown inline
- **AI features (Groq by default)** — natural-language employee search, HR assistant chatbot, and workforce insights

## Project Structure

```
src/
├── components/
│   ├── LoginComponent.jsx          # Login form
│   ├── RegisterComponent.jsx       # Registration form
│   ├── ProtectedRoute.jsx          # Route guard (auth + role)
│   ├── HeaderComponent.jsx         # Nav bar with user info + logout
│   ├── FooterComponent.jsx
│   ├── ListEmployeeComponent.jsx   # Paginated/searchable employee table
│   ├── EmployeeComponent.jsx       # Add/edit employee form
│   ├── ListDepartmentComponent.jsx # Department table (admin)
│   └── DepartmentComponent.jsx     # Add/edit department form (admin)
├── context/
│   └── AuthContext.jsx             # Auth state + role helpers
├── services/
│   ├── api.js                      # Axios instance + JWT/401 interceptors
│   ├── AuthService.js              # login/register/logout/token helpers
│   ├── EmployeeService.js          # Employee API calls
│   └── DepartmentService.js        # Department API calls
├── App.jsx                         # Routing + AuthProvider
└── main.jsx                        # Entry point
```

## Getting Started

### Prerequisites
- Node.js 18+
- The Worknexus backend running (default `http://localhost:8080`)

### Configuration
Copy the example env file and adjust if your backend runs elsewhere:
```bash
cp .env.example .env
```
| Variable | Description | Default |
|----------|-------------|---------|
| `VITE_API_BASE_URL` | Backend base URL | `http://localhost:8080` by default. Use `http://localhost:8081` with the [local demo setup](../LOCAL_SETUP.md#run-without-containers). |

### Run
```bash
npm ci
npm run dev
```
Open http://localhost:3000.

Run `npm run lint` and `npm run build` to verify frontend changes. The [demo checklist](../Worknexus_PLAN.md#milestone-4-working-demo) covers account approval, directory edits, pagination and error handling.

Open **My Leave** as a linked employee or manager, **Leave Reviews** as an assigned manager, or **Leave Assignments** as admin. The [UI testing guide](../UI_TEST_GUIDE.md) covers the leave workflow and existing screens.

Open **HR Assistant** to ask about leave or the workforce. Linked employees and managers can also choose dates directly, inspect the preview, and select **Confirm leave request**. The direct leave actions remain available when the model is unavailable.

### Optional initial admin login
- **username:** `admin`
- **password:** `your configured WORKNEXUS_ADMIN_PASSWORD`

### AI features
See [backend AI provider setup](../OPENAI_SETUP.md). Never set an API key in React.

## Tech Stack

- **React 18** + **React Router 6**
- **Vite** (build/dev server)
- **Axios** (HTTP with interceptors)
- **Bootstrap 5** (styling)

