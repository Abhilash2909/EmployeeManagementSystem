# EMS Frontend

React single-page app for the Employee Management System. It talks to the Spring Boot backend over a secured REST API using **JWT authentication**, with **role-based UI**, employee/department management, search, filtering, and pagination.

## Features

- **JWT auth flow** — login & registration; token stored in `localStorage` and attached to every request
- **Role-based UI** — `ADMIN`, `MANAGER`, `EMPLOYEE` see different actions/nav
- **Protected routes** — unauthenticated users are redirected to `/login`; auto-logout on `401`
- **Employee management** — rich form (phone, designation, salary, status, joining date, department)
- **Department management** — admin-only CRUD
- **Search, filter & pagination** — on the employee list (keyword, department, status)
- **Server-side validation surfacing** — backend field errors shown inline
- **AI features (OpenAI Responses API)** — natural-language employee search, HR assistant chatbot, and workforce insights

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
- The EMS backend running (default `http://localhost:8080`)

### Configuration
Copy the example env file and adjust if your backend runs elsewhere:
```bash
cp .env.example .env
```
| Variable | Description | Default |
|----------|-------------|---------|
| `VITE_API_BASE_URL` | Backend base URL | `http://localhost:8080` |

### Run
```bash
npm install
npm run dev
```
Open http://localhost:3000.

### Optional initial admin login
- **username:** `admin`
- **password:** `your configured EMS_ADMIN_PASSWORD`

### AI features
See [backend OpenAI setup](../OPENAI_SETUP.md). Never set an API key in React.

## Tech Stack

- **React 18** + **React Router 6**
- **Vite** (build/dev server)
- **Axios** (HTTP with interceptors)
- **Bootstrap 5** (styling)

