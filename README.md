# Multi-Tenant ERP Application

Java 21 microservices ERP for multiple colleges (tenants) with JWT auth, tenant-isolated PostgreSQL data, React UI, and RabbitMQ events.

## 1. Project overview

A small multi-tenant ERP where **College A / B / C** share one deployment but never see each other’s data. Tenant identity comes from the **JWT**, not from the frontend body.

## 2. Architecture

```
React
  ↓
API Gateway
  ↓
Auth Service / Student Service / Course Service
  ↓
PostgreSQL
  ↓
Tenant A / Tenant B / Tenant C
```

```
React (port 3000)
        │
        ▼
API Gateway (8080)  ── JWT validation + routing + unauthorized error responses
        │
        ├── /api/auth/**,/api/tenants/**,/api/users/** → Auth Service (8081)
        ├── /api/students/** → Student Service (8082)
        └── /api/courses/**  → Course Service (8083)
                │
                ├── PostgreSQL (shared DB + tenant_id column)
                └── RabbitMQ (course/tenant events)
```

### Tenant isolation by layer

| Layer | How isolation is maintained |
|---|---|
| React | Displays only API data for the logged-in tenant; never sends/trusts `tenantId` for filtering |
| API Gateway | Validates JWT; blocks missing/invalid tokens; forwards `Authorization: Bearer` |
| Microservices | JWT filter extracts `tenantId` into `TenantContext`; all queries use JWT tenant only |
| PostgreSQL | Shared database with `tenant_id` on business tables + indexes (`idx_students_tenant_id`, etc.) |
| Tenants | COLLEGE001 / COLLEGE002 / COLLEGE003 rows are never mixed in service queries |

## 3. Technology stack

- **Java 21**, Spring Boot 3.4, Spring Security, Spring Data JPA, Spring Cloud Gateway
- **PostgreSQL 16** + **Flyway**
- **RabbitMQ** (course/tenant events)
- **JWT** access + refresh tokens (JJWT)
- **React 18** + Vite + React Router + Axios
- **Docker Compose**

## 4. Setup instructions

### Prerequisites

- JDK 21
- Maven Wrapper (`./mvnw` included)
- Docker + Docker Compose (recommended)
- Node.js 20+ (for local frontend only)

### Quick start (Docker)

```bash
cd Multi-Tenant-ERP-Application
docker compose up --build
```

- Frontend: http://localhost:3000  
- API Gateway: http://localhost:8080  
- RabbitMQ UI: http://localhost:15672 (guest/guest)

## 5. Database configuration

| Property | Value |
|---|---|
| Host | `localhost` (or `postgres` in Docker) |
| Port | `5432` in containers; host mapped to **`15432`** in `docker-compose.yml` |
| Database | `erp_db` |
| User / password | `erp` / `erp` |

Each service uses its own Flyway history table (`flyway_auth_history`, `flyway_student_history`, `flyway_course_history`) on the shared database, with `baseline-on-migrate` enabled so services can start safely after another service has already created objects in `public`.

Reference SQL: `database/schema.sql`, `database/seed.sql`.

## 6. How to run backend services (local)

```bash
# infrastructure
docker compose up -d postgres rabbitmq

# build
./mvnw clean package -DskipTests

# run (separate terminals) — use host port 15432 for Compose Postgres
export DB_HOST=localhost DB_PORT=15432 DB_NAME=erp_db DB_USER=erp DB_PASSWORD=erp
export RABBITMQ_HOST=localhost

java -jar auth-service/target/auth-service-1.0.0-SNAPSHOT.jar
java -jar student-service/target/student-service-1.0.0-SNAPSHOT.jar
java -jar course-service/target/course-service-1.0.0-SNAPSHOT.jar
java -jar api-gateway/target/api-gateway-1.0.0-SNAPSHOT.jar
```

## 7. How to run React

```bash
cd frontend
npm install
npm run dev
```

Vite proxies `/api` to `http://localhost:8080`.

## 8. API documentation

### Auth

- `POST /api/auth/login` `{ "username", "password" }`
- `POST /api/auth/refresh` `{ "refreshToken" }`
- `GET /api/tenants` (SUPER_ADMIN)
- `POST /api/tenants` (SUPER_ADMIN)
- `PATCH /api/tenants/{code}/status` (SUPER_ADMIN)
- `GET|POST /api/users` (SUPER_ADMIN / TENANT_ADMIN)

### Students

- `GET /api/students`
- `GET /api/students/{id}`
- `POST /api/students`
- `PUT /api/students/{id}`
- `DELETE /api/students/{id}`

### Courses

- `GET /api/courses`
- `GET /api/courses/{id}`
- `POST /api/courses`
- `PUT /api/courses/{id}`
- `DELETE /api/courses/{id}`

All protected routes require `Authorization: Bearer <accessToken>`.

## 9. JWT implementation

Access token claims:

```json
{
  "sub": "admin@collegeA.com",
  "userId": 2,
  "tenantId": "COLLEGE001",
  "role": "TENANT_ADMIN",
  "iat": ...,
  "exp": ...
}
```

- Access token TTL: 1 hour  
- Refresh token TTL: 7 days (stored in `refresh_tokens`)  
- Shared secret via `JWT_SECRET` / `app.jwt.secret`

## 10. Multi-tenancy implementation

- Shared DB, `tenant_id` on `users`, `students`, `courses`
- On login, JWT embeds `tenantId`
- Services read tenant only from `TenantContext` (JWT), never from request body
- Repository methods always include `tenantId` (`findByTenantId`, `findByIdAndTenantId`)

## 11. Sample login credentials

Password for all seeded users: **`password`**

| Username | Role | Tenant |
|---|---|---|
| `superadmin@erp.local` | SUPER_ADMIN | PLATFORM |
| `admin@collegeA.com` | TENANT_ADMIN | COLLEGE001 |
| `user@collegeA.com` | USER | COLLEGE001 |
| `admin@collegeB.com` | TENANT_ADMIN | COLLEGE002 |
| `user@collegeB.com` | USER | COLLEGE002 |
| `admin@collegeC.com` | TENANT_ADMIN | COLLEGE003 |

## 12. Sample tenant data

| Code | Name | Status |
|---|---|---|
| COLLEGE001 | ABC College | ACTIVE |
| COLLEGE002 | XYZ College | ACTIVE |
| COLLEGE003 | PQR College | ACTIVE |

## Roles & permissions

| Role | Permissions |
|---|---|
| SUPER_ADMIN | Create/deactivate tenants, users, students, courses |
| TENANT_ADMIN | Create users/students/courses within own tenant |
| USER | View students & courses only |

## RabbitMQ

- Exchange: `erp.events` (topic)
- Routing keys: `course.event`, `tenant.event`
- Student service consumes course + tenant events
- Course service consumes tenant events

## Tests

```bash
./mvnw test
```

Covers JWT validation/expiry, login success/failure, tenant-scoped student access, and USER write denial.

## Repository layout

```
multi-tenant-erp/
├── api-gateway/
├── auth-service/
├── student-service/
├── course-service/
├── common/
├── frontend/
├── database/
├── docker/
├── docker-compose.yml
└── README.md
```
