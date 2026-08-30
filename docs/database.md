# Database

## Entity-Relationship Overview

```
┌────────────┐        1:1        ┌────────────┐
│    User     │◄───────────────►│  Customer   │
│            │                   │            │
│ id          │                   │ id          │
│ username    │                   │ firstName   │
│ email       │                   │ lastName    │
│ password    │                   │ email       │
│ role        │                   │ phoneNumber │
│ enabled     │                   │ address     │
└────────────┘                   └──────┬─────┘
                                          │ 1:N
                                          ▼
                                   ┌────────────┐
                                   │  Account    │
                                   │            │
                                   │ id          │
                                   │ accountNumber│
                                   │ accountType │
                                   │ balance     │
                                   │ status      │
                                   └──────┬─────┘
                                          │ N:1 (x2: sender / receiver)
                                          ▼
                                   ┌──────────────┐
                                   │ Transaction   │
                                   │              │
                                   │ id            │
                                   │ reference     │
                                   │ type          │
                                   │ amount        │
                                   │ senderAccount │ (nullable — null for DEPOSIT)
                                   │ receiverAccount│ (nullable — null for WITHDRAWAL)
                                   └──────────────┘
```

## Tables

### `users`
Authentication record only. One row per login credential.

| Column | Type | Notes |
|---|---|---|
| id | BIGINT | PK, auto-increment |
| username | VARCHAR | UNIQUE, NOT NULL |
| email | VARCHAR | UNIQUE, NOT NULL |
| password | VARCHAR | BCrypt hash, never plain text |
| role | ENUM | `ADMIN`, `CUSTOMER` |
| enabled | BOOLEAN | Account can be disabled without deleting it |
| created_at, updated_at | DATETIME | Managed by Hibernate `@CreationTimestamp`/`@UpdateTimestamp` |

### `customers`
Profile data, separated from `users` so authentication concerns never mix with
business/contact data.

| Column | Type | Notes |
|---|---|---|
| id | BIGINT | PK |
| first_name, last_name | VARCHAR | |
| email | VARCHAR | UNIQUE |
| phone_number, address | VARCHAR | |
| user_id | BIGINT | FK → `users.id`, UNIQUE (enforces 1:1) |

### `accounts`
| Column | Type | Notes |
|---|---|---|
| id | BIGINT | PK |
| account_number | VARCHAR | UNIQUE, generated server-side, never client-supplied |
| account_type | ENUM | `SAVINGS`, `CHECKING` |
| balance | DECIMAL(19,4) | **Never `FLOAT`/`DOUBLE`** — precision is critical for money |
| status | ENUM | `ACTIVE`, `FROZEN`, `CLOSED` |
| customer_id | BIGINT | FK → `customers.id` |

### `transactions`
| Column | Type | Notes |
|---|---|---|
| id | BIGINT | PK |
| transaction_reference | VARCHAR | UNIQUE, `TXN-<uuid>` |
| type | ENUM | `DEPOSIT`, `WITHDRAWAL`, `TRANSFER` |
| amount | DECIMAL(19,4) | Always positive; direction is implied by `type` and which FK is set |
| sender_account_id | BIGINT | FK → `accounts.id`, NULLABLE (null for `DEPOSIT`) |
| receiver_account_id | BIGINT | FK → `accounts.id`, NULLABLE (null for `WITHDRAWAL`) |

## Key Design Decisions

- **`User` and `Customer` are separate tables** rather than one merged table, so
  authentication fields (password, role) never leak into business-facing DTOs, and a
  `Customer` could theoretically exist without login access in the future (e.g. an
  imported customer with no portal account yet) without a schema change.
- **`BigDecimal` / `DECIMAL(19,4)` for all money fields** — floating point types
  (`float`/`double`) introduce rounding errors unacceptable in a banking system.
- **`spring.jpa.hibernate.ddl-auto=update`** is used for development convenience in this
  project. In a real production system this would be replaced with a proper migration
  tool (Flyway or Liquibase) and `ddl-auto=validate`, so schema changes are explicit,
  reviewed, and reversible.
