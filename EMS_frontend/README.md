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
- **AI features (local LLM via Ollama)** — natural-language employee search, HR assistant chatbot, and workforce insights — no API keys, runs offline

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

### Default login (seeded by backend)
- **username:** `admin`
- **password:** `admin123`

### AI features (Ollama)
The AI features use a local Ollama LLM. To enable them:
1. Install Ollama from https://ollama.com
2. Start the server: `ollama serve`
3. Pull a model: `ollama pull llama3.1` (or set `OLLAMA_MODEL` on the backend to a model you have)
4. The backend must be running with Ollama accessible at `http://localhost:11434` (configurable via `OLLAMA_BASE_URL`)

If Ollama is not running, AI endpoints return a 503 error with a helpful message; the rest of the app works normally.

## Tech Stack

- **React 18** + **React Router 6**
- **Vite** (build/dev server)
- **Axios** (HTTP with interceptors)
- **Bootstrap 5** (styling)

