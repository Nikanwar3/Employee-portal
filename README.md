# Enterprise Employee Management & Leave Portal

A REST backend for managing employees, departments, leave requests, attendance, and payroll, secured with JWT-based authentication and role-based access control (Admin / HR / Employee).

## Tech Stack

- Java 21
- Spring Boot 3.3 (Web, Security, Data JPA, Validation, Mail, Actuator)
- Spring Security + JWT (jjwt)
- Hibernate / PostgreSQL
- Maven
- Docker & Docker Compose
- springdoc-openapi (Swagger UI)
- JUnit 5 + Mockito

## Features

- JWT authentication (`/api/auth/login`)
- Role-based access control: `ADMIN`, `HR`, `EMPLOYEE`
- Employee CRUD (create/update by Admin & HR, soft-delete/deactivate by Admin)
- Department management
- Leave application, approval/rejection workflow, cancellation, and leave-balance tracking
- Attendance check-in/check-out and manual marking by HR/Admin
- Payroll generation from attendance + approved leave, with payslip email notification
- Audit log of key actions (create/update/approve/etc.), persisted to the `audit_logs` table
- Centralized error handling with a consistent JSON error shape
- API documentation via Swagger UI

## Running locally

### Prerequisites

- JDK 21
- PostgreSQL running locally (or use Docker Compose, see below)

### With Maven

```bash
./mvnw spring-boot:run
```

By default the app connects to `jdbc:postgresql://localhost:5432/employee_portal` with user/password `postgres`/`postgres`. Override via environment variables:

| Variable | Default |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/employee_portal` |
| `DB_USERNAME` | `postgres` |
| `DB_PASSWORD` | `postgres` |
| `JWT_SECRET` | dev placeholder — **set a strong secret in production** |
| `JWT_EXPIRATION_MS` | `86400000` (24h) |
| `MAIL_ENABLED` | `false` (emails are logged, not sent, unless enabled) |
| `MAIL_HOST` / `MAIL_USERNAME` / `MAIL_PASSWORD` | SMTP credentials, used when `MAIL_ENABLED=true` |

### With Docker Compose

```bash
docker compose up --build
```

This starts PostgreSQL and the application together. The API is available at `http://localhost:8080`.

## API Documentation

Once running, Swagger UI is available at:

```
http://localhost:8080/swagger-ui.html
```

## Seeding the first admin user

There is no public self-registration endpoint by design — employee accounts (including the first `ADMIN`) are created directly via SQL or by temporarily calling `EmployeeService`/inserting into the `employees` table with a BCrypt-hashed password, then used to log in and create further users via `POST /api/employees`.

## Key Endpoints

| Method | Path | Access | Description |
|---|---|---|---|
| POST | `/api/auth/login` | Public | Authenticate and receive a JWT |
| POST | `/api/employees` | Admin, HR | Create an employee |
| GET | `/api/employees` | Admin, HR | List employees |
| GET | `/api/employees/me` | Any authenticated user | Current employee's profile |
| PUT | `/api/employees/{id}` | Admin, HR | Update an employee |
| DELETE | `/api/employees/{id}` | Admin | Deactivate an employee |
| POST | `/api/departments` | Admin, HR | Create a department |
| GET | `/api/departments` | Any authenticated user | List departments |
| POST | `/api/leaves` | Any authenticated user | Apply for leave |
| GET | `/api/leaves/me` | Any authenticated user | My leave requests |
| GET | `/api/leaves/pending` | Admin, HR | Pending leave requests |
| POST | `/api/leaves/{id}/review` | Admin, HR | Approve/reject a leave request |
| POST | `/api/leaves/{id}/cancel` | Owner | Cancel a leave request |
| POST | `/api/attendance/check-in` | Any authenticated user | Check in for today |
| POST | `/api/attendance/check-out` | Any authenticated user | Check out for today |
| POST | `/api/attendance/mark` | Admin, HR | Manually mark attendance |
| POST | `/api/payroll/generate` | Admin, HR | Generate a payslip for a month |
| GET | `/api/payroll/me` | Any authenticated user | My payslips |

## Running tests

```bash
./mvnw test
```

Tests run against an in-memory H2 database (see `src/test/resources/application.yml`) and do not require PostgreSQL.
