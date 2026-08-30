# Architecture

## Overview

`banking-backend` follows a classic **layered architecture**. Each layer has exactly one
responsibility, and dependencies only flow downward (a layer never calls back up to the
layer above it).

```
Client (Postman / Swagger / Frontend)
        │
        ▼
┌───────────────────┐
│   Security         │  JwtAuthenticationFilter → authenticates every request
├───────────────────┤
│   Controller        │  Receives HTTP, validates DTOs, calls Service, returns response
├───────────────────┤
│   Service           │  Business rules, @Transactional boundaries
├───────────────────┤
│   Repository        │  Spring Data JPA — database access only
├───────────────────┤
│   JPA / Hibernate    │  ORM — maps Java objects to SQL tables
├───────────────────┤
│   MySQL             │  Persistent storage
└───────────────────┘
```

## Why Layered Architecture

- **Separation of concerns** — a bug in validation logic is isolated to the Controller;
  a bug in a balance calculation is isolated to the Service. Each layer can be reasoned
  about independently.
- **Testability** — the Service layer can be unit-tested with Mockito without touching
  a real database (see `src/test/java`), because it only depends on Repository
  *interfaces*, not concrete database code.
- **Replaceability** — the Repository layer could be swapped from JPA/Hibernate to
  another persistence technology without changing a single line of Controller or
  Service code, because Services depend on `Repository` interfaces, not implementations.

## Package Structure

```
com.bank
├── config          Swagger/OpenAPI configuration
├── controller      REST endpoints (thin — no business logic)
├── service         Business logic interfaces
│   └── impl        Business logic implementations
├── repository      Spring Data JPA repositories
├── entity          JPA entities (database tables)
├── dto
│   ├── request     Input shapes, validated with Jakarta Validation
│   └── response    Output shapes, never expose entities directly
├── mapper          Entity ↔ DTO conversion
├── exception       Custom exceptions + GlobalExceptionHandler
├── security        JWT, Spring Security configuration
├── specification   Dynamic query filters (JpaSpecificationExecutor)
└── util            Small stateless helpers (account number generation, security context access)
```

## Request Lifecycle Example — `POST /api/v1/transactions/transfer`

1. **JwtAuthenticationFilter** intercepts the request, validates the `Authorization: Bearer <token>`
   header, and populates Spring Security's context if the token is valid.
2. **SecurityConfig** checks whether the authenticated user is allowed to reach this endpoint
   (any authenticated user, in this case — transfer ownership is enforced at the Service layer).
3. **TransactionController.transfer()** validates the `TransferRequest` body (`@Valid`) and
   delegates to `TransactionService`.
4. **TransactionServiceImpl.transfer()**, wrapped in `@Transactional`, looks up both accounts,
   checks business rules (active status, sufficient balance, not the same account), updates
   both balances, and persists a `Transaction` record — all inside one atomic database transaction.
5. **TransactionMapper** converts the saved `Transaction` entity into a `TransactionResponse` DTO.
6. **ApiResponse.success(...)** wraps the DTO in a consistent response envelope and is returned
   to the client with HTTP `201 Created`.

If any step in 3–5 throws an exception, `GlobalExceptionHandler` catches it and returns a
consistent JSON error shape, and the `@Transactional` boundary ensures the database is left
unchanged (no partial transfer is ever persisted).
