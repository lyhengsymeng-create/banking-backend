# Architecture

## 1. Overview

The Banking Backend uses a layered Spring Boot architecture. The main dependency direction is from the HTTP/controller layer toward services, then repositories and persistence.

```text
Client (Swagger UI / Postman / frontend)
                  |
                  v
        Spring Security Filter Chain
          | JWT authentication
          | URL authorization
                  |
                  v
             Controllers
          | HTTP mapping
          | DTO validation
          | response status/envelope
                  |
                  v
          Service interfaces
                  |
                  v
        Service implementations
          | business rules
          | transaction boundaries
          | coordination of repositories
                  |
                  v
       Spring Data JPA repositories
                  |
                  v
          Hibernate / MySQL
```

The architecture separates HTTP concerns, business operations, persistence, and API data contracts. Controllers should delegate business work to services rather than implement banking rules themselves.

## 2. Package structure

The current Java namespace is `com.banking_backend`.

```text
com.banking_backend
├── controller
├── dto
│   ├── request
│   └── response
├── entity
├── exception
├── mapper
├── repository
├── security
├── service
│   └── impl
├── specification
├── util
└── config
```

Package responsibilities:

| Package | Responsibility |
|---|---|
| `controller` | Maps HTTP routes, receives request DTOs, invokes services, returns HTTP responses |
| `dto.request` | Defines request payloads and Jakarta Validation constraints |
| `dto.response` | Defines response payloads and common response envelopes |
| `entity` | JPA-persisted domain entities and enums |
| `exception` | Domain exceptions and `GlobalExceptionHandler` |
| `mapper` | Converts between entities and response DTOs |
| `repository` | Spring Data JPA persistence interfaces |
| `security` | JWT filter/service, user-details loading, and Spring Security configuration |
| `service` | Business service contracts |
| `service.impl` | Business logic implementations |
| `specification` | Dynamic query criteria where used |
| `util` | Shared helper classes |
| `config` | Application configuration classes where present |

The package list describes the current architectural organization; individual classes may be added or moved as the project evolves.

## 3. Layer responsibilities

### Controller layer

Controllers are annotated REST components. They:
- Define routes and HTTP methods.
- Bind path variables, query parameters, and JSON request bodies.
- Trigger request validation with `@Valid`.
- Call service interfaces.
- Return `ApiResponse<T>` and appropriate HTTP status codes.

Current controller groups:
- `AuthController`
- `AdminController`
- `CustomerController`
- `AccountController`
- `TransactionController`

### DTO layer

Request DTOs define the accepted input contract. Examples include:
- `RegisterRequest`
- `LoginRequest`
- `CreateStaffRequest`
- `CustomerRequest`
- `AccountRequest`
- `DepositRequest`
- `WithdrawalRequest`
- `TransferRequest`

Response DTOs define what the API returns, including `ApiResponse<T>`, `AuthResponse`, `StaffResponse`, and resource-specific response records.

This prevents controllers from returning JPA entities directly and keeps the API contract separate from persistence structure.

### Service layer

The service interfaces define operations used by controllers. Implementations coordinate repositories and enforce application/business rules.

Examples of responsibilities:
- Registration creates a user with the CUSTOMER role and an associated customer profile.
- Staff creation assigns STAFF on the server and is restricted to ADMIN.
- Account operations enforce account lifecycle rules.
- Transaction operations coordinate balance and transaction-record changes.

Write operations that need atomic database changes should execute within service-level transaction boundaries.

### Repository layer

Repositories use Spring Data JPA to load and persist entities. They isolate database access from controller code and most business logic.

### Entity and persistence layer

JPA entities represent persisted users, customers, accounts, and transactions. Hibernate maps entity state to MySQL tables.

## 4. Authentication and authorization

### Authentication flow

```text
Client
  |
  | POST /api/v1/auth/login
  v
AuthController
  |
  v
AuthService
  |
  v
AuthenticationManager
  |
  v
DaoAuthenticationProvider
  |
  v
CustomUserDetailsService + PasswordEncoder
  |
  v
JWT service signs token
  |
  v
Client receives token
```

Passwords are checked using Spring Security's configured BCrypt `PasswordEncoder`. The JWT service signs the token using the configured `JWT_SECRET`.

### Request authentication flow

```text
Incoming request
      |
      v
JwtAuthenticationFilter
      |
      | Extract Bearer token
      | Validate signature and token claims
      | Load user details
      v
SecurityContext
      |
      v
SecurityConfig authorization rules
      |
      +--> Public route: allow
      |
      +--> ADMIN-only route: require ADMIN
      |
      +--> Other route: require authentication
      |
      v
Controller
```

The application is configured as stateless: Spring Security does not create an HTTP session for authentication.

### Current authorization rules

| Route | Rule |
|---|---|
| `/api/v1/auth/**` | Public |
| Swagger UI and OpenAPI paths | Public |
| `POST /api/v1/admin/staff` | ADMIN only |
| `DELETE /api/v1/customers/**` | ADMIN only |
| All other requests | Authenticated |

`@EnableMethodSecurity` is enabled. The staff-creation service operation also applies method-level ADMIN authorization as defense in depth.

### Role assignment

- Public registration always assigns `CUSTOMER`; the registration request does not accept a role.
- The ADMIN staff-creation operation assigns `STAFF`; the request does not accept a role.
- `ADMIN` accounts must be provisioned through a controlled administrative/bootstrap process; public registration must not be used to create an ADMIN.

## 5. Request lifecycle example: transfer

For `POST /api/v1/transactions/transfer`:

1. The request enters the Spring Security filter chain.
2. `JwtAuthenticationFilter` checks the Bearer token and establishes the authenticated principal when valid.
3. `SecurityConfig` requires authentication for the route.
4. `TransactionController` binds and validates `TransferRequest`.
5. The controller delegates to `TransactionService`.
6. The service implementation applies transaction business rules and performs the required persistence operations within its transaction boundary.
7. The saved transaction is mapped to a response DTO.
8. The controller returns a `201 Created` response wrapped in `ApiResponse`.

If an exception occurs during a transactional write operation, Spring's transaction management can roll back the database work covered by that transaction.

## 6. Transaction and money handling

Money request fields use `BigDecimal` rather than binary floating-point types. This avoids the representation and rounding problems associated with `float` and `double`.

Deposit, withdrawal, and transfer are service operations. A transfer affects both the sender and receiver accounts and must be treated as one atomic unit of work: either all required database changes commit, or the transaction rolls back.

The API returns transaction response DTOs rather than exposing persistence entities.

## 7. Validation and exception handling

Request records use Jakarta Validation annotations such as:
- `@NotBlank`
- `@NotNull`
- `@Email`
- `@Size`
- `@Positive`

Controllers invoke validation using `@Valid`.

`GlobalExceptionHandler` maps application exceptions to the common `ApiResponse` structure. Current handled cases include:
- Resource not found → `404`.
- Duplicate resource → `409`.
- Insufficient balance → `409`.
- Invalid transaction → `400`.
- Request validation failure → `400` with field errors.
- Bad login credentials → `401`.
- Unauthorized business action / access denied → `403`.
- Unexpected exception → `500` with a generic client-facing message while the exception is logged server-side.

Some authentication failures are processed by Spring Security before reaching controller advice, so their response formatting should be verified against the running configuration.

## 8. Database relationships

The current conceptual data model is documented in [database.md](database.md). At a high level:

```text
User 1 -------- 1 Customer
                  |
                  | 1
                  |
                  N
                Account
                  |
                  | referenced as sender and/or receiver
                  |
              Transaction
```

The `User` stores authentication identity and role information. `Customer` stores profile information. An `Account` belongs to a customer. A `Transaction` may reference a sender account, a receiver account, or both depending on transaction type.

See [database.md](database.md) for the entity/table summary.

## 9. Runtime configuration and deployment

The application reads runtime configuration from environment variables, including:
- `SERVER_PORT`
- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `JWT_SECRET`
- `JWT_EXPIRATION`

The repository includes a Dockerfile and Docker Compose setup for the backend and MySQL. Compose passes database and JWT settings into the application container and waits for the MySQL health check before starting the backend service.

The local configuration currently uses development-oriented settings such as Hibernate schema auto-update, SQL logging, and a MySQL URL with SSL disabled. These must be reviewed and changed before any production deployment.

## 10. Testing approach

The test source tree includes service-level tests and Spring MVC / security tests. The project uses the Spring Boot testing stack, JUnit, Mockito, and Spring Security Test.

The tests are intended to verify business behavior and access-control rules independently of manual API testing. Run the current test suite from the repository root:

```powershell
.\mvnw.cmd clean test
```

A successful test run is evidence for the code and configuration at that commit; rerun tests after changing implementation or documentation examples that require code changes.

## 11. Known scope and production gaps

This architecture is suitable for demonstrating backend engineering concepts, but the repository should not be described as a production banking platform.

Before production use, the project would need, at minimum:
- Reviewed database migrations instead of relying on `ddl-auto=update`.
- TLS for database connections and hardened deployment networking.
- Managed secrets and a documented rotation procedure.
- Explicit token revocation / logout strategy if required.
- Auditing, monitoring, alerting, backup, and disaster-recovery procedures.
- Stronger operational controls and a security review.
- Domain-specific authorization and ownership policies verified against business requirements.
- Load, concurrency, integration, and security testing appropriate to the intended environment.
- Compliance and legal review for the jurisdiction and financial services involved.
