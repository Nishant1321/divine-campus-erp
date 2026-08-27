Sure. Here is the same project description with the Markdown `*` formatting removed and cleaned up for readability.

# Multi-Tenant ERP Application

Java 21 microservices ERP for multiple colleges (tenants) with JWT authentication, tenant-isolated PostgreSQL data, React UI, and RabbitMQ events.

## 1. Project Overview

A small multi-tenant ERP where College A, College B, and College C share one deployment but can never see each other's data.

Tenant identity comes from the JWT, not from the frontend request body.

## 2. Architecture

Full architecture write-up with diagrams and tenant isolation per layer:

ARCHITECTURE.md (Assessment §24)

```text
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

Detailed request flow:

```text
React (port 3000)
        │
        ▼
API Gateway (8080)
        │
        ├── JWT validation
        ├── Request routing
        └── Unauthorized error responses
        │
        ├── /api/auth/**, /api/tenants/**, /api/users/**
        │                         ↓
        │                   Auth Service (8081)
        │
        ├── /api/students/** → Student Service (8082)
        │                         │
        │                         └── WebSocket /ws/**
        │
        └── /api/courses/** → Course Service (8083)
                                  │
                                  ├── PostgreSQL
                                  │
                                  └── RabbitMQ
```

### Tenant Isolation by Layer

| Layer         | How isolation is maintained                                                                                |
| ------------- | ---------------------------------------------------------------------------------------------------------- |
| React         | Displays only API data belonging to the logged-in tenant. It never sends or trusts tenantId for filtering. |
| API Gateway   | Validates JWT, blocks missing or invalid tokens, and forwards the Authorization Bearer token.              |
| Microservices | JWT filter extracts tenantId into TenantContext. All queries use the tenant ID from the JWT.               |
| PostgreSQL    | Shared database with tenant_id on business tables and tenant-based indexes.                                |
| Tenants       | COLLEGE001, COLLEGE002, and COLLEGE003 data are never mixed in service queries.                            |

## 3. Technology Stack

* Java 21
* Spring Boot 3.4
* Spring Security
* Spring Data JPA
* Spring Cloud Gateway
* PostgreSQL 16
* Flyway
* RabbitMQ
* JWT access and refresh tokens using JJWT
* React 18
* Vite
* React Router
* Axios
* Docker Compose

## 4. Setup Instructions

### Prerequisites

* JDK 21
* Maven Wrapper (`./mvnw`)
* Docker and Docker Compose
* Node.js 20+ for local frontend development

### Quick Start Using Docker

```bash
cd Multi-Tenant-ERP-Application
docker compose up --build
```

Services:

* Frontend: [http://localhost:3000](http://localhost:3000)
* API Gateway: [http://localhost:8080](http://localhost:8080)
* RabbitMQ Management UI: [http://localhost:15672](http://localhost:15672)
* RabbitMQ username: guest
* RabbitMQ password: guest

## 5. Database Configuration

| Property  | Value                                |
| --------- | ------------------------------------ |
| Host      | localhost, or postgres inside Docker |
| Port      | 5432 inside containers               |
| Host Port | 15432                                |
| Database  | erp_db                               |
| Username  | erp                                  |
| Password  | erp                                  |

Each service uses its own Flyway history table:

* flyway_auth_history
* flyway_student_history
* flyway_course_history

Flyway `baseline-on-migrate` is enabled so services can start safely even when another service has already created objects in the shared public schema.

Reference SQL files:

```text
database/schema.sql
database/seed.sql
```

## 6. Running Backend Services Locally

Start infrastructure:

```bash
docker compose up -d postgres rabbitmq
```

Build the project:

```bash
./mvnw clean package -DskipTests
```

Configure environment variables:

```bash
export DB_HOST=localhost
export DB_PORT=15432
export DB_NAME=erp_db
export DB_USER=erp
export DB_PASSWORD=erp
export RABBITMQ_HOST=localhost
```

Run each service in a separate terminal:

```bash
java -jar auth-service/target/auth-service-1.0.0-SNAPSHOT.jar
```

```bash
java -jar student-service/target/student-service-1.0.0-SNAPSHOT.jar
```

```bash
java -jar course-service/target/course-service-1.0.0-SNAPSHOT.jar
```

```bash
java -jar api-gateway/target/api-gateway-1.0.0-SNAPSHOT.jar
```

## 7. Running React Frontend

```bash
cd frontend
npm install
npm run dev
```

The Vite development server proxies `/api` requests to:

```text
http://localhost:8080
```

## 8. API Documentation

### Authentication APIs

```text
POST /api/auth/login
POST /api/auth/refresh
GET  /api/tenants
POST /api/tenants
PATCH /api/tenants/{code}/status
GET  /api/users
POST /api/users
```

Permissions:

* `/api/tenants` requires SUPER_ADMIN
* Tenant user management requires SUPER_ADMIN or TENANT_ADMIN

### Student APIs

```text
GET    /api/students
GET    /api/students/{id}
POST   /api/students
PUT    /api/students/{id}
DELETE /api/students/{id}
```

### Course APIs

```text
GET    /api/courses
GET    /api/courses/{id}
POST   /api/courses
PUT    /api/courses/{id}
DELETE /api/courses/{id}
```

All protected APIs require:

```http
Authorization: Bearer <accessToken>
```

## 9. JWT Implementation

Access token contains the following claims:

```json
{
  "sub": "admin@collegeA.com",
  "userId": 2,
  "tenantId": "COLLEGE001",
  "role": "TENANT_ADMIN",
  "iat": "...",
  "exp": "..."
}
```

Token configuration:

* Access token TTL: 1 hour
* Refresh token TTL: 7 days
* Refresh tokens are stored in the `refresh_tokens` table
* JWT secret is configured using `JWT_SECRET` or `app.jwt.secret`

## 10. Multi-Tenancy Implementation

The application uses shared-database multi-tenancy.

Business tables contain:

```text
tenant_id
```

Tenant-aware tables include:

* users
* students
* courses

During login:

```text
User Login
    ↓
Auth Service
    ↓
JWT Generated
    ↓
tenantId added to JWT
    ↓
JWT sent to frontend
```

For every protected request:

```text
JWT
 ↓
JWT Filter
 ↓
Extract tenantId
 ↓
TenantContext
 ↓
Service Layer
 ↓
Repository
 ↓
PostgreSQL
```

The tenant ID is never trusted from the request body.

Repositories use tenant-specific queries such as:

```text
findByTenantId()
findByIdAndTenantId()
```

This prevents College A from accessing College B or College C data.

## 11. Sample Login Credentials

Password for all seeded users:

```text
password
```

| Username                                            | Role         | Tenant     |
| --------------------------------------------------- | ------------ | ---------- |
| [superadmin@erp.local](mailto:superadmin@erp.local) | SUPER_ADMIN  | PLATFORM   |
| [admin@collegeA.com](mailto:admin@collegeA.com)     | TENANT_ADMIN | COLLEGE001 |
| [user@collegeA.com](mailto:user@collegeA.com)       | USER         | COLLEGE001 |
| [admin@collegeB.com](mailto:admin@collegeB.com)     | TENANT_ADMIN | COLLEGE002 |
| [user@collegeB.com](mailto:user@collegeB.com)       | USER         | COLLEGE002 |
| [admin@collegeC.com](mailto:admin@collegeC.com)     | TENANT_ADMIN | COLLEGE003 |

## 12. Sample Tenant Data

| Code       | Name        | Status |
| ---------- | ----------- | ------ |
| COLLEGE001 | ABC College | ACTIVE |
| COLLEGE002 | XYZ College | ACTIVE |
| COLLEGE003 | PQR College | ACTIVE |

## 13. Roles and Permissions

| Role         | Permissions                                                 |
| ------------ | ----------------------------------------------------------- |
| SUPER_ADMIN  | Create and deactivate tenants, users, students, and courses |
| TENANT_ADMIN | Create users, students, and courses within their own tenant |
| USER         | View students and courses only                              |

## 14. RabbitMQ

RabbitMQ is used for asynchronous communication between services.

Exchange:

```text
erp.events
```

Exchange type:

```text
topic
```

Routing keys:

```text
course.event
tenant.event
student.event
```

Event flow:

```text
Course Service
      ↓
RabbitMQ
      ↓
Student Service
```

```text
Auth/Tenant Service
      ↓
RabbitMQ
      ↓
Student Service
Course Service
```

Student Service consumes:

* course events
* tenant events

Course Service consumes:

* tenant events

## 15. WebSocket Real-Time Updates

Student Service provides STOMP over SockJS at:

```text
/ws
```

The WebSocket endpoint is routed through the API Gateway.

Connection:

```text
SockJS(/ws?access_token=<JWT>)
```

Tenant-specific topics:

```text
/topic/tenant.{tenantId}.students
/topic/tenant.{tenantId}.courses
```

When a student or course is created, updated, or deleted, the backend publishes a `RealtimeUpdate` event.

React uses the `useTenantRealtime` hook to refresh the relevant lists when an event is received.

There is no interval-based polling.

WebSocket security ensures that a client cannot subscribe to another tenant's topic.

## 16. Testing

Run all tests:

```bash
./mvnw test
```

The test suite covers:

* JWT validation
* JWT expiration
* Successful login
* Failed login
* Tenant-scoped student access
* Cross-tenant access prevention
* USER write-operation denial
* Authentication and authorization

## 17. Repository Layout

```text
multi-tenant-erp/
│
├── api-gateway/
│
├── auth-service/
│
├── student-service/
│
├── course-service/
│
├── common/
│
├── frontend/
│
├── database/
│
├── docker/
│
├── docker-compose.yml
│
└── README.md
```

## 18. Overall Request Flow

```text
                    ┌─────────────────┐
                    │   React 18 UI   │
                    │   Port: 3000    │
                    └────────┬────────┘
                             │
                             │ JWT
                             ▼
                    ┌─────────────────┐
                    │  API Gateway    │
                    │   Port: 8080    │
                    │                 │
                    │ JWT Validation  │
                    │ Routing         │
                    └────────┬────────┘
                             │
             ┌───────────────┼────────────────┐
             │               │                │
             ▼               ▼                ▼
      ┌─────────────┐ ┌─────────────┐ ┌─────────────┐
      │    Auth     │ │   Student   │ │   Course    │
      │   Service   │ │   Service   │ │   Service   │
      │    8081     │ │    8082     │ │    8083     │
      └──────┬──────┘ └──────┬──────┘ └──────┬──────┘
             │               │                │
             └───────────────┼────────────────┘
                             │
                             ▼
                    ┌─────────────────┐
                    │  PostgreSQL 16  │
                    │                 │
                    │    erp_db       │
                    │                 │
                    │ tenant_id       │
                    └─────────────────┘
                             │
                             │
                    ┌────────▼────────┐
                    │    RabbitMQ     │
                    │   erp.events    │
                    └─────────────────┘
```

### Key Security Principle

The most important rule of this application is:

```text
Never trust tenantId from the frontend.
```

The tenant is determined from the authenticated JWT:

```text
JWT
 ↓
tenantId
 ↓
TenantContext
 ↓
Service
 ↓
Repository
 ↓
PostgreSQL
```

Therefore, even if a user modifies a request such as:

```json
{
  "tenantId": "COLLEGE002"
}
```

the backend ignores that value and uses the tenant ID contained in the authenticated JWT.
