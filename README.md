# Worknexus

Worknexus is a full-stack employee and leave management application with **JWT authentication**, **role-based access control**, and optional **AI features** configured for Groq.

<div align="center">

[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.1-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-18-blue.svg)](https://react.dev/)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

[Features](#-features) • [Quick Start](#-quick-start) • [Tech Stack](#-tech-stack) • [Documentation](#-documentation) • [API](#-api-endpoints)

</div>

---

## ✨ Features

### Core Functionality
- 🔐 **JWT Authentication** - Secure token-based auth with BCrypt
- 👥 **Role-Based Access Control** - Admin, Manager, Employee roles
- 📊 **Employee Management** - Full CRUD with pagination & filtering
- 🏢 **Department Management** - Organize employees by department
- 📄 **Advanced Search** - Multi-criteria filtering (name, dept, status, salary)
- 📈 **Audit Trail** - Automatic timestamps for all records

### AI-Powered Features (Optional Groq Integration)
- 🔍 **Natural Language Search** - "Show me active engineers earning over 80k"
- 💬 **HR Assistant** - Ask about workforce statistics, your leave balance, or the cited leave policy. Preview a leave request and confirm the exact dates before submitting.
- 📊 **Workforce Insights** - AI-generated analytics and recommendations

### Developer Experience
- 📚 **Interactive API Docs** - Swagger UI with JWT token support
- 🐳 **Docker Support** - One-command setup with Docker Compose
- ✅ **Comprehensive Tests** - Unit and Spring integration tests
- 📖 **Learning Documentation** - 10 detailed guides explaining every concept

---

## 🚀 Quick Start

### Option 1: Docker Compose (Recommended - 2 minutes)

```bash
# Clone the repository
git clone https://github.com/Abhilash2909/Worknexus.git Worknexus
cd Worknexus

cp .env.example .env
# Fill DB_PASSWORD and JWT_SECRET in .env first. Generate JWT_SECRET with openssl rand -base64 32.
# Optional first start only: set WORKNEXUS_ADMIN_PASSWORD (12+ characters).
docker-compose up --build

# Access the application
```

- **Frontend**: http://localhost:3000
- **Backend API**: http://localhost:8080
- **Swagger UI**: http://localhost:8080/swagger-ui.html

New accounts cannot log in until an admin approves them on the Accounts page and links each one to an employee record. Salary and phone are visible to admins, managers and the employee they belong to. Set WORKNEXUS_ADMIN_PASSWORD before first startup to create admin, then remove it and recreate the backend container. If the frontend runs anywhere other than http://localhost:3000, set WORKNEXUS_CORS_ALLOWED_ORIGINS. See [Worknexus plan and setup](Worknexus_PLAN.md).

---

### Option 2: Local Development

#### Prerequisites
- Java 21+ | Node.js 18+ | MySQL 8.0 | Groq for optional AI features

For the Windows setup with `worknexus_dev` and port 8081, see [Local setup](LOCAL_SETUP.md#run-without-containers). For sample employees, managers, and leave requests, see [Seed local demo data](LOCAL_SETUP.md#seed-local-demo-data).

#### Backend Setup
```bash
cd Worknexus_backend
cp .env.example .env  # Configure MySQL credentials, JWT_SECRET and optional WORKNEXUS_ADMIN_PASSWORD
./mvnw spring-boot:run
```

#### Frontend Setup
```bash
cd Worknexus_frontend
npm ci
npm run dev
```

#### AI Features Setup (Optional)
Follow the [AI provider setup](OPENAI_SETUP.md) to configure Groq. The key belongs on the backend. Use synthetic data only.

---

## 🛠️ Tech Stack

### Backend
- **Language**: Java 21
- **Framework**: Spring Boot 3.3.1 (Web, Data JPA, Security, Validation)
- **Authentication**: JWT (jjwt 0.12) + BCrypt
- **Database**: MySQL 8.0 (H2 for tests)
- **ORM**: Hibernate / JPA
- **API Docs**: SpringDoc OpenAPI / Swagger
- **AI/LLM**: Groq Responses API by default
- **Build**: Maven 3.9+
- **Testing**: JUnit 5, Mockito, AssertJ

### Frontend
- **Library**: React 18
- **Routing**: React Router 6
- **HTTP**: Axios
- **UI**: Bootstrap 5
- **Build**: Vite

### DevOps
- Docker & Docker Compose
- Flyway schema migrations
- GitHub Actions for backend tests and packaging, frontend lint and build, and Docker image builds on `main`
- Spring Boot Actuator (planned)

---

## 🏗️ Architecture

### Layered Backend Architecture
```
React Frontend (Port 3000)
        │ HTTP + JWT
        ▼
┌─── Spring Boot Backend (Port 8080) ───┐
│  Controller → Service → Repository    │
│  (REST API)   (Logic)   (Data Access) │
└───────────┬───────────────────────────┘
            │ JDBC
            ▼
      MySQL Database
```

### Security Flow
1. User logs in → Validate credentials → Generate JWT token
2. Client stores token → Send in Authorization header
3. JwtAuthenticationFilter validates token
4. SecurityConfig checks role permissions
5. Request proceeds to controller

---

## 📚 Documentation

### Learning Guides (`Worknexus_backend/docs/learning/`)

| Guide | What You'll Learn |
|-------|-------------------|
| [00-START-HERE](Worknexus_backend/docs/learning/00-START-HERE.md) | Overview and reading guide |
| [01-big-picture](Worknexus_backend/docs/learning/01-big-picture.md) | Backend fundamentals & request flow |
| [02-project-structure](Worknexus_backend/docs/learning/02-project-structure.md) | Every folder/package explained |
| [03-spring-boot-core](Worknexus_backend/docs/learning/03-spring-boot-core.md) | Spring, Beans, DI, IoC |
| [04-the-layers](Worknexus_backend/docs/learning/04-the-layers.md) | Controller → Service → Repository |
| [05-jpa-and-database](Worknexus_backend/docs/learning/05-jpa-and-database.md) | Entities, JPA, relationships |
| [06-security-and-jwt](Worknexus_backend/docs/learning/06-security-and-jwt.md) | Spring Security, JWT, roles |
| [07-validation-and-errors](Worknexus_backend/docs/learning/07-validation-and-errors.md) | Bean Validation, error handling |
| [08-design-patterns](Worknexus_backend/docs/learning/08-design-patterns.md) | Patterns used in the project |
| [09-glossary](Worknexus_backend/docs/learning/09-glossary.md) | Quick definitions & annotations |
| [10-ai-features](Worknexus_backend/docs/learning/10-ai-features.md) | How the AI features work |

### Additional Documentation
- **[Milestone feature map](MILESTONE_FEATURES.md)** - Planned features and acceptance checks for all six release milestones
- **[Browser testing guide](UI_TEST_GUIDE.md)** - Test the directory, accounts, AI, and leave from the UI
- **[Local setup and Compose](LOCAL_SETUP.md)** - Configure MySQL, the backend, and frontend, then run an end-to-end test
- **[Historical documentation](docs/archive/)** - Original codebase review, enhancement roadmap, and GitHub setup guide
- **[Backend README](Worknexus_backend/README.md)** - Backend-specific docs
- **[Frontend README](Worknexus_frontend/README.md)** - Frontend-specific docs

---

## 🔌 API Endpoints

### Authentication (Public)
- `POST /api/auth/register` - Register new user
- `POST /api/auth/login` - Login and get JWT token

### Employees (Authenticated)
- `GET /api/employees` - List with pagination (All roles)
- `GET /api/employees/{id}` - Get by ID (All roles)
- `POST /api/employees` - Create (Admin, Manager)
- `PUT /api/employees/{id}` - Update (Admin, Manager)
- `DELETE /api/employees/{id}` - Delete (Admin, Manager)

### Departments (Authenticated)
- `GET /api/departments` - List all (All roles)
- `GET /api/departments/{id}` - Get by ID (All roles)
- `POST /api/departments` - Create (Admin only)
- `PUT /api/departments/{id}` - Update (Admin only)
- `DELETE /api/departments/{id}` - Delete (Admin only)

### AI Features (Authenticated)
- `POST /api/ai/search` - Natural language search (All roles)
- `POST /api/ai/chat` - HR assistant chatbot (All roles)
- `GET /api/ai/insights` - Workforce analytics (Admin, Manager)

**Interactive API docs**: http://localhost:8080/swagger-ui.html

---

## 🧪 Testing

```bash
# Backend tests
cd Worknexus_backend
./mvnw test

# Frontend build
cd Worknexus_frontend
npm run build
```

---

## 🐳 Docker Commands

```bash
# Start all services
docker-compose up -d

# View logs
docker-compose logs -f

# Stop services
docker-compose down

# Rebuild after changes
docker-compose up --build
```

---

## 📊 Project Stats

- **Backend**: ~50 Java classes, 3,000+ LOC
- **Frontend**: ~15 React components, 2,000+ LOC  
- **Documentation**: 10 learning guides, 15,000+ words
- **Test Coverage**: 70%+ (target)
- **API Endpoints**: 15+ RESTful endpoints
- **Database Tables**: 3 main tables + audit fields

---

## 🎯 What You'll Learn

✅ Clean architecture & separation of concerns  
✅ Spring Boot ecosystem (Web, Data JPA, Security)  
✅ JWT authentication & RBAC  
✅ RESTful API design with pagination  
✅ JPA relationships & query optimization  
✅ Exception handling & validation  
✅ React context & protected routes  
✅ Docker containerization  
✅ Hosted AI integration with Groq
✅ OpenAPI / Swagger documentation  

---

## 🤝 Contributing

Contributions welcome! Fork, create a feature branch, commit, push, and open a PR.

---

## 📝 License

MIT License - see [LICENSE](LICENSE) file for details.

---

## 👤 Author

**Abhilash**

- GitHub: [@Abhilash2909](https://github.com/Abhilash2909)
- [Release milestones](MILESTONE_FEATURES.md)

---

## 🔮 Roadmap

### ✅ Phase 1 (Complete)
- JWT authentication
- Role-based access control
- CRUD operations
- AI features with Groq
- Comprehensive documentation

### 🔄 Phase 2 (In Progress)
- Database migrations (Flyway)
- 70%+ test coverage
- Spring Boot Actuator
- Request/response logging

### 📅 Phase 3 (Planned)
- Employee audit trail
- File upload (profile pictures)
- Export to CSV/Excel
- Email notifications

### 💡 Phase 4 (Future)
- Real-time updates (WebSocket)
- Advanced analytics
- GraphQL API
- Microservices architecture

---

<div align="center">

**⭐ If this project helps you learn, please give it a star!**

Made with ❤️ and ☕ by Abhilash

</div>
