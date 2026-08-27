# Architecture Documentation

Project: Multi-Tenant ERP Application  
Requirement:Section 24 – Architecture Documentation

This document explains the system architecture and how tenant isolation is maintained at each layer.

---

## 1. High-level architecture diagram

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

### Expanded runtime view

```
┌─────────────────────────────────────────────────────────────┐
│                         React UI                            │
│              (Login, Dashboard, Students, Courses)          │
│                         :3000                               │
└────────────────────────────┬────────────────────────────────┘
                             │  HTTPS / HTTP
                             │  Authorization: Bearer <JWT>
                             ▼
┌─────────────────────────────────────────────────────────────┐
│                       API Gateway                           │
│                         :8080                               │
│   • Route /api/auth/**,/api/tenants/**,/api/users/**        │
│   • Route /api/students/**                                  │
│   • Route /api/courses/**                                   │
│   • Route /ws/** (WebSocket / SockJS)                       │
│   • Validate JWT (block missing / invalid tokens)           │
│   • Forward Authorization header to services                │
└──────────────┬─────────────────┬─────────────────┬──────────┘
               │                 │                 │
               ▼                 ▼                 ▼
      ┌────────────────┐ ┌────────────────┐ ┌────────────────┐
      │  Auth Service  │ │Student Service │ │ Course Service │
      │     :8081      │ │     :8082      │ │     :8083      │
      │ login/refresh  │ │ student CRUD   │ │ course CRUD    │
      │ tenants/users  │ │ WebSocket hub  │ │ RabbitMQ pub   │
      │ JWT issue      │ │ tenant filter  │ │ tenant filter  │
      └───────┬────────┘ └───────┬────────┘ └───────┬────────┘
              │                  │                  │
              │         ┌────────┴────────┐         │
              │         │    RabbitMQ     │         │
              │         │  erp.events     │         │
              │         └────────┬────────┘         │
              │                  │                  │
              └──────────────────┼──────────────────┘
                                 ▼
┌─────────────────────────────────────────────────────────────┐
│                     PostgreSQL (erp_db)                     │
│              Shared database + tenant_id column             │
│                                                             │
│   ┌─────────────┐  ┌─────────────┐  ┌─────────────┐         │
│   │  Tenant A   │  │  Tenant B   │  │  Tenant C   │         │
│   │ COLLEGE001  │  │ COLLEGE002  │  │ COLLEGE003  │         │
│   │ ABC College │  │ XYZ College │  │ PQR College │         │
│   └─────────────┘  └─────────────┘  └─────────────┘         │
└─────────────────────────────────────────────────────────────┘
```

### Request flow (as required)

```
React
  → Authorization: Bearer JWT
  → API Gateway
  → Microservice
  → JWT Validation
  → Extract tenantId
  → Database Query (filtered by tenantId)
```

---

## 2. Component responsibilities

| Component | Responsibility |
|---|---|
| React | Login, dashboard, student/course UI; stores JWT; never trusted for tenant filtering |
| API Gateway | Single entry point; routes traffic; validates JWT; blocks unauthorized calls |
| Auth Service | Login, password check, JWT create/validate, refresh tokens, tenants, users, roles |
| Student Service | Tenant-scoped student CRUD; WebSocket push for live updates |
| Course Service| Tenant-scoped course CRUD; publishes course events to RabbitMQ |
| PostgreSQL| Shared schema; every business row tagged with `tenant_id` |
| RabbitMQ | Async events (course/student/tenant) between services |

---

## 3. Tenant isolation at each layer

### 3.1 React (presentation layer)

- After login, the UI shows user name, role, and tenant name/code.
- Lists (students/courses) are loaded only from backend APIs.
- The frontend must not decide tenant scope by sending a body field such as:

```json
{ "tenantId": "COLLEGE002" }
```

- Even if a user tampers with frontend code or request payloads, isolation still holds because the backend ignores client-supplied tenant IDs and uses the JWT instead.
- WebSocket subscriptions are tenant-scoped topics (`/topic/tenant.{tenantId}.students|courses`). The server rejects subscriptions to another tenant’s topic.

Isolation rule: React is untrusted for tenancy. It only displays what the API returns for the authenticated tenant.

---

### 3.2 API Gateway (edge layer)

- All browser traffic enters through the gateway (`:8080`).
- Gateway checks `Authorization: Bearer <accessToken>` for protected routes.
- Missing/invalid/expired JWT → 401 Unauthorized (structured error).
- Valid JWT is forwarded unchanged to the target microservice.
- Routing:
  - `/api/auth/**`, `/api/tenants/**`, `/api/users/**` → Auth Service
  - `/api/students/**` → Student Service
  - `/api/courses/**` → Course Service
  - `/ws/**` → Student Service (STOMP/SockJS)

Isolation rule: Unauthenticated callers never reach domain services for protected APIs.

---

### 3.3 Microservices (application layer)

#### JWT → security context

Each service validates the JWT and extracts:

- `sub` (username)
- `userId`
- `tenantId`
- `role`
- `iat` / `exp`

These values are stored in a request-scoped `TenantContext` (ThreadLocal).

#### Data access always uses JWT tenant

Repositories query with tenant from context, for example:

- `findByTenantId(tenantId)`
- `findByIdAndTenantId(id, tenantId)`

So:

- Tenant A (`COLLEGE001`) never receives Tenant B rows.
- Looking up another tenant’s id returns **404 Not Found** (not the foreign row).

#### Role-based authorization (Spring Security)

| Role | Permissions |
|---|---|
| `SUPER_ADMIN` | Create/deactivate tenants, create users, create/view/update/delete students & courses |
| `TENANT_ADMIN` | Create users (own tenant), create/view/update/delete students & courses (own tenant) |
| `USER` | View students (and courses for display); cannot create/update/delete |

Isolation rule: Tenant comes only from authenticated JWT/`TenantContext`, never from request body.

---

### 3.4 PostgreSQL (data layer)

Preferred model from the assessment: shared database + `tenant_id` column**.

Key tables:

- `tenants`, `users`, `roles`, `refresh_tokens`
- `students` (`tenant_id`, indexes)
- `courses` (`tenant_id`, indexes)

Example student rows:

| id | tenant_id | name |
|---|---|---|
| 1 | COLLEGE001 | Rahul |
| 2 | COLLEGE001 | Amit |
| 3 | COLLEGE002 | John |
| 4 | COLLEGE002 | David |

Index example:

```sql
CREATE INDEX idx_students_tenant_id ON students(tenant_id);
```

When `COLLEGE001` is logged in, queries are effectively:

```sql
SELECT * FROM students WHERE tenant_id = 'COLLEGE001';
```

**Isolation rule:** Physical rows for different colleges share tables but are partitioned by `tenant_id` and always filtered in application queries.

---

### 3.5 Tenant A / Tenant B / Tenant C (logical isolation)

| Tenant code | Name | Example admin |
|---|---|---|
| `COLLEGE001` | ABC College | `admin@collegeA.com` |
| `COLLEGE002` | XYZ College | `admin@collegeB.com` |
| `COLLEGE003` | PQR College | `admin@collegeC.com` |

Each user’s JWT embeds their `tenantId`. That claim is the only tenant key used for student/course reads and writes.

Cross-tenant attempt example:

1. User from COLLEGE001 logs in → JWT has `"tenantId":"COLLEGE001"`.
2. User calls `GET /api/students/3` where id `3` belongs to COLLEGE002.
3. Service runs `findByIdAndTenantId(3, "COLLEGE001")` → empty → 404.

Isolation rule:Logical tenants never share readable/writable domain data, even though they share one PostgreSQL database.

---

## 4. Security attack the architecture prevents

| Attack | Why it fails |
|---|---|
| Frontend sends `"tenantId":"COLLEGE002"` in JSON body | Backend ignores it; uses JWT tenant |
| Call student API without token | Gateway returns 401 |
| Use expired / tampered JWT | Gateway/service validation fails |
| USER tries `POST /api/students` | Spring Security returns 403 |
| Subscribe WebSocket to another tenant topic | Subscription interceptor rejects it |

---

## 5. Supporting infrastructure

### RabbitMQ

- Exchange: `erp.events`
- Used for course/student/tenant domain events
- Student service consumes course events and fans them out over WebSocket

### WebSocket (optional real-time path)

```
React  →  SockJS /ws?access_token=JWT  →  Gateway  →  Student Service
                ↓
     /topic/tenant.{tenantId}.students
     /topic/tenant.{tenantId}.courses
```

Still tenant-isolated: JWT on handshake + topic subscription checks.

---

## 6. Summary

| Layer | Isolation mechanism |
|---|---|
| React | No trusted tenant input; displays API-scoped data only |
| API Gateway | JWT required; routes + rejects unauthorized |
| Auth / Student / Course services | JWT → `TenantContext` → tenant-filtered queries + RBAC |
| PostgreSQL | Shared DB with `tenant_id` + indexes |
| Tenant A/B/C | Separate logical data sets under COLLEGE001/002/003 |

This design satisfies the assessment architecture requirement:

React → API Gateway → Auth/Student/Course Services → PostgreSQL → Tenant A / Tenant B / Tenant C**, with tenant isolation enforced at every layer.
