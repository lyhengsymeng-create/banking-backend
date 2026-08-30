# Banking Backend

A layered Spring Boot REST API for a simple core-banking system — customer management,
account management, and money transactions (deposit / withdraw / transfer) — built as a
capstone project to practice production-style backend architecture, security, and testing.

## 1. Overview

`banking-backend` lets a customer register, log in, open accounts, and move money
between accounts safely. It's built around one core guarantee: **a money transfer never
loses money**, even if something fails mid-operation — enforced with database
transactions, not just careful coding.

## 2. Features

- JWT-based authentication and role-based authorization (`ADMIN` / `CUSTOMER`)
- Customer profile management (CRUD)
- Account management: open, freeze, activate, search/filter/paginate
- Deposit, withdraw, and **atomic** transfer between accounts
- Full transaction history per account
- Centralized, consistent error handling for every endpoint
- Interactive API docs via Swagger UI
- Unit-tested business logic (JUnit 5 + Mockito)
- Fully containerized with Docker Compose (app + MySQL)

## 3. Technology Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1 |
| Data Access | Spring Data JPA / Hibernate |
| Database | MySQL 8 |
| Security | Spring Security, JWT (jjwt) |
| Validation | Jakarta Bean Validation |
| API Docs | springdoc-openapi (Swagger UI) |
| Testing | JUnit 5, Mockito, AssertJ |
| Build | Maven |
| Containerization | Docker, Docker Compose |

## 4. Architecture

Layered architecture — Controller → Service → Repository → Database — with a dedicated
DTO layer so API contracts never expose JPA entities directly. Full write-up in
[`docs/architecture.md`](docs/architecture.md).

```
Client → Security (JWT) → Controller → Service (@Transactional) → Repository → MySQL
```

## 5. Project Structure

```
banking-backend/
├── src/main/java/com/bank/
│   ├── config/          Swagger/OpenAPI configuration
│   ├── controller/       REST endpoints
│   ├── service/          Business logic (interfaces + impl/)
│   ├── repository/       Spring Data JPA repositories
│   ├── entity/           JPA entities
│   ├── dto/               request/ and response/ DTOs
│   ├── mapper/            Entity ↔ DTO conversion
│   ├── exception/         Custom exceptions + global handler
│   ├── security/          JWT + Spring Security config
│   ├── specification/     Dynamic query filters
│   └── util/               Small stateless helpers
├── src/main/resources/
│   └── application.properties
├── src/test/java/com/bank/service/impl/   Unit tests
├── docs/                  Architecture, database, API, and decision docs
├── Dockerfile
├── docker-compose.yml
├── .env.example
└── pom.xml
```

## 6. Database Overview

Four tables: `users` (auth), `customers` (profile, 1:1 with `users`), `accounts`
(N:1 with `customers`), `transactions` (references sender/receiver `accounts`).
Full schema and ER diagram in [`docs/database.md`](docs/database.md).

## 7. How to Run Locally

**Prerequisites:** Java 21, Maven, a running MySQL 8 instance.

```bash
# 1. Create the database
mysql -u root -p -e "CREATE DATABASE banking1_db;"

# 2. Clone and enter the project
git clone <your-repo-url>
cd banking-backend

# 3. Run
mvn spring-boot:run
```

The app starts on **`http://localhost:8081`** by default (configurable — see
[Environment Variables](#9-environment-variables)).

## 8. How to Run with Docker

**Prerequisites:** Docker Desktop running.

```bash
cp .env.example .env
# edit .env with real values (DB password, JWT secret, etc.)

docker compose up --build
```

This starts MySQL and the application together; the app waits for MySQL's health
check before starting, so no manual timing is needed.

```bash
docker compose down          # stop everything
docker compose down -v       # stop and also delete the database volume
```

## 9. Environment Variables

| Variable | Default (local) | Purpose |
|---|---|---|
| `SERVER_PORT` | `8081` | Port the app listens on |
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://localhost:3306/banking1_db...` | Database connection string |
| `SPRING_DATASOURCE_USERNAME` | `root` | Database username |
| `SPRING_DATASOURCE_PASSWORD` | `root` | Database password |
| `JWT_SECRET` | (dev default in `application.properties`) | Signing key for JWTs — **use a real secret in production** |
| `JWT_EXPIRATION` | `86400000` | Token lifetime in milliseconds (24h) |

See `.env.example` for the full list used by Docker Compose.

## 10. Swagger / OpenAPI Access

Once running, open:

```
http://localhost:8081/swagger-ui.html
```

Register or log in via `/api/v1/auth`, copy the returned JWT, click **Authorize** in
Swagger UI, paste the token, and every protected endpoint becomes testable directly
from the browser.

## 11. Testing

```bash
mvn test
```

Unit tests cover the core business logic: deposit, withdraw, and transfer (success and
every failure path — insufficient balance, frozen account, same-account transfer),
account lifecycle, and registration validation. See `src/test/java/com/bank/service/impl/`.

## 12. Example API Flow

```
1. POST /api/v1/auth/register        → create account, receive JWT
2. POST /api/v1/accounts             → open Account A (balance: 0)
3. POST /api/v1/transactions/deposit → fund Account A
4. POST /api/v1/accounts             → open Account B
5. POST /api/v1/transactions/transfer→ move money from A to B
6. GET  /api/v1/transactions/account/{A} → confirm both transactions appear
```

Full request/response examples for every endpoint: [`docs/api.md`](docs/api.md).

---

## Further Reading

- [`docs/architecture.md`](docs/architecture.md) — layer responsibilities, request lifecycle
- [`docs/database.md`](docs/database.md) — schema, ER diagram
- [`docs/api.md`](docs/api.md) — full endpoint reference
- [`docs/decisions.md`](docs/decisions.md) — why the project is built the way it is

## Author

Built as a capstone internship project to practice layered Spring Boot architecture,
JWT security, transactional business logic, and Docker deployment.
