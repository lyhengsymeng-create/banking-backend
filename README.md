# Banking Backend

A RESTful banking backend built with Java 21 and Spring Boot 4.1.1. The project demonstrates layered backend architecture, JWT authentication, role-based authorization, customer and account management, and transactional money operations.

> **Project scope:** This is an educational/capstone backend project. It is not a production-ready banking platform and has not been represented as independently audited or certified.

## Contents

- [Overview](#overview)
- [Features](#features)
- [Technology stack](#technology-stack)
- [Architecture](#architecture)
- [Roles and access control](#roles-and-access-control)
- [Project structure](#project-structure)
- [Prerequisites](#prerequisites)
- [Run locally](#run-locally)
- [Run with Docker Compose](#run-with-docker-compose)
- [Configuration](#configuration)
- [API documentation](#api-documentation)
- [Testing](#testing)
- [Important development and production notes](#important-development-and-production-notes)

## Overview

The application exposes versioned HTTP endpoints under `/api/v1`. It supports public customer registration and login, authenticated customer and account operations, deposits, withdrawals, transfers, transaction history, and an ADMIN-only endpoint for creating STAFF accounts.

The API uses request and response DTOs rather than exposing JPA entities directly. Monetary request fields use `BigDecimal`, and transaction write operations are handled by the service layer.

## Features

- User registration and login.
- JWT-based stateless authentication.
- Role model: `ADMIN`, `STAFF`, and `CUSTOMER`.
- Public registration always creates a `CUSTOMER` account; the public request does not accept a role.
- ADMIN-only STAFF account creation.
- BCrypt password hashing through Spring Security's `PasswordEncoder`.
- Customer profile create, read, update, list, and ADMIN-only delete endpoints.
- Account opening, lookup, pagination, freeze, and activate operations.
- Deposit, withdrawal, and transfer operations.
- Transaction history lookup by account number.
- Jakarta Bean Validation on request DTOs.
- Centralized application exception handling through `GlobalExceptionHandler`.
- Swagger UI / OpenAPI documentation.
- MySQL persistence with Spring Data JPA / Hibernate.
- Dockerfile and Docker Compose configuration for the application and MySQL.
- Automated tests using the Spring Boot test stack, JUnit, Mockito, and Spring Security Test.

## Technology stack

| Area | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1.1 |
| Build | Maven |
| Web | Spring MVC |
| Persistence | Spring Data JPA, Hibernate |
| Database | MySQL 8 |
| Security | Spring Security |
| Token | JJWT 0.13.0 |
| Password hashing | BCrypt |
| Validation | Jakarta Bean Validation |
| API documentation | Springdoc OpenAPI / Swagger UI |
| Tests | Spring Boot Test, JUnit, Mockito, Spring Security Test |
| Containerization | Docker, Docker Compose |
| Compiler / annotation processing | Maven Compiler Plugin with explicit Lombok annotation processor |

## Architecture

The application follows a layered structure:

```text
HTTP Client
    |
    v
Spring Security Filter Chain
    |-- JWT authentication filter
    |-- URL authorization rules
    v
REST Controllers
    |-- Request validation
    |-- HTTP status and response envelope
    v
Service interfaces and implementations
    |-- Business rules
    |-- Transaction boundaries
    v
Spring Data JPA Repositories
    v
Hibernate / MySQL
```

Controllers handle HTTP concerns and delegate business operations to services. Services coordinate repository access and business rules. Repositories provide persistence operations. DTOs define the API contract, while entities represent persisted data.

See [docs/architecture.md](docs/architecture.md) for the detailed request flow and package responsibilities.

## Roles and access control

The current role enum contains:

- `ADMIN`
- `STAFF`
- `CUSTOMER`

The configured URL authorization rules are:

| Endpoint group | Access |
|---|---|
| `/api/v1/auth/**` | Public |
| `/swagger-ui/**`, `/v3/api-docs/**`, `/swagger-ui.html` | Public |
| `POST /api/v1/admin/staff` | ADMIN only |
| `DELETE /api/v1/customers/**` | ADMIN only |
| All other requests | Authenticated user |

The `createStaff` service operation also has method-level ADMIN authorization. Public registration assigns `CUSTOMER` on the server and does not accept a role field.

## Project structure

The Java package root is `com.banking_backend`.

```text
banking-backend/
├── src/
│   ├── main/
│   │   ├── java/com/banking_backend/
│   │   │   ├── config/          # Application / API configuration, where present
│   │   │   ├── controller/      # REST controllers
│   │   │   ├── dto/
│   │   │   │   ├── request/     # Validated request records
│   │   │   │   └── response/    # API response records
│   │   │   ├── entity/          # JPA entities and enums
│   │   │   ├── exception/       # Domain exceptions and global handler
│   │   │   ├── mapper/          # Entity-to-response mapping
│   │   │   ├── repository/      # Spring Data JPA repositories
│   │   │   ├── security/        # JWT and Spring Security components
│   │   │   ├── service/         # Service interfaces
│   │   │   │   └── impl/        # Service implementations
│   │   │   ├── specification/   # Dynamic query specifications, where used
│   │   │   └── util/            # Shared utility classes
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       └── java/com/banking_backend/
├── docs/
│   ├── api.md
│   ├── architecture.md
│   ├── database.md
│   └── decisions.md
├── .env.example
├── Dockerfile
├── docker-compose.yml
├── mvnw
├── mvnw.cmd
└── pom.xml
```

Some folders may contain additional classes as the project evolves. The package root above reflects the current Java namespace.

## Prerequisites

For a local run:

- JDK 21.
- MySQL 8 running locally.
- Git.
- Maven, or use the included Maven Wrapper (`mvnw` / `mvnw.cmd`).

For Docker:

- Docker Desktop or Docker Engine with the Docker Compose plugin.

## Run locally

### 1. Clone the repository

```powershell
git clone https://github.com/lyhengsymeng-create/banking-backend.git
cd banking-backend
```

### 2. Create the database

Create the database in MySQL:

```sql
CREATE DATABASE banking1_db;
```

The default local datasource URL points to `localhost:3306/banking1_db`. The default local username is `root`.

### 3. Set required environment variables

`SPRING_DATASOURCE_PASSWORD` and `JWT_SECRET` have no fallback values in `application.properties`; set them before starting the application.

PowerShell example (use your own local database password and a newly generated random secret):

```powershell
$env:SPRING_DATASOURCE_PASSWORD = "your-local-mysql-password"
$env:JWT_SECRET = "your-long-random-secret"
```

For a real deployment, use a cryptographically generated signing key appropriate for the configured JWT algorithm. Do not use the example string above as a production secret.

Optional settings:

```powershell
$env:SERVER_PORT = "8081"
$env:SPRING_DATASOURCE_URL = "jdbc:mysql://localhost:3306/banking1_db?allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC"
$env:SPRING_DATASOURCE_USERNAME = "root"
$env:JWT_EXPIRATION = "86400000"
```

### 4. Run the application

Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

macOS / Linux:

```bash
./mvnw spring-boot:run
```

The default HTTP port is `8081`.

## Run with Docker Compose

The Compose configuration reads its values from a `.env` file in the repository root.

### 1. Create your local environment file

PowerShell:

```powershell
Copy-Item .env.example .env
```

macOS / Linux:

```bash
cp .env.example .env
```

Edit `.env` and replace every placeholder password and the JWT secret with your own values. The `.env` file is excluded from Git; never commit real credentials.

The Compose file uses these variables:

| Variable | Purpose |
|---|---|
| `DB_NAME` | MySQL database name |
| `DB_USER` | Application database username |
| `DB_PASSWORD` | Application database password |
| `DB_ROOT_PASSWORD` | MySQL root password used by the container |
| `JWT_SECRET` | JWT signing key |
| `JWT_EXPIRATION` | JWT lifetime in milliseconds |

### 2. Start the services

```powershell
docker compose up --build
```

The Compose configuration starts MySQL and waits for its health check before starting the backend container.

### 3. Stop the services

```powershell
docker compose down
```

To also remove the named database volume and its persisted data:

```powershell
docker compose down -v
```

**Warning:** `docker compose down -v` deletes the database volume. Do not run it if you need to keep the local database contents.

## Configuration

The main configuration is in `src/main/resources/application.properties`.

| Property | Environment variable | Default / behavior |
|---|---|---|
| Server port | `SERVER_PORT` | `8081` |
| Datasource URL | `SPRING_DATASOURCE_URL` | Local MySQL URL for `banking1_db` |
| Datasource username | `SPRING_DATASOURCE_USERNAME` | `root` |
| Datasource password | `SPRING_DATASOURCE_PASSWORD` | Required; no fallback |
| JWT signing secret | `JWT_SECRET` | Required; no fallback |
| JWT expiration | `JWT_EXPIRATION` | `86400000` ms (24 hours) |

Do not put real credentials in tracked files, source code, screenshots, issue reports, or commit messages. If a credential has ever been committed to a public repository, rotate it; changing the current configuration does not remove the old value from Git history.

## API documentation

- Detailed endpoint reference: [docs/api.md](docs/api.md)
- Swagger UI (while running): `http://localhost:8081/swagger-ui.html`
- OpenAPI JSON (while running): `http://localhost:8081/v3/api-docs`

Protected endpoints require:

```http
Authorization: Bearer <JWT>
```

## Testing

Run the complete test suite:

Windows PowerShell:

```powershell
.\mvnw.cmd clean test
```

macOS / Linux:

```bash
./mvnw clean test
```

Run a focused test class:

```powershell
.\mvnw.cmd -Dtest=AuthServiceImplTest test
```

The repository contains service tests and controller security tests. Test outcomes should be verified against the current checkout; do not treat a previous successful run as proof that later changes still pass.

## Important development and production notes

This repository is an educational backend project. Before any real production use, additional engineering, security review, operational controls, and compliance work would be required.

Current configuration includes development-oriented settings such as:

- `spring.jpa.hibernate.ddl-auto=update`.
- `spring.jpa.show-sql=true`.
- A local datasource URL with `useSSL=false`.

For production, use reviewed database migrations and schema validation, disable SQL logging unless appropriately controlled, use TLS for database connections, manage secrets with a secret manager, configure backups and monitoring, and perform a full security and operational review. The current repository should not be described as production-certified or suitable for handling real customer funds.

## Further reading

- [API Reference](docs/api.md)
- [Architecture](docs/architecture.md)
- [Database](docs/database.md)
- [Technical Decisions](docs/decisions.md)
