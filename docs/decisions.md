# Technical Decisions

A running log of notable decisions made while building this project, and why.

## 1. `BigDecimal` instead of `double`/`float` for all monetary values

`double`/`float` use binary floating-point representation, which cannot exactly
represent most decimal fractions (e.g. `0.1 + 0.2 != 0.3` in IEEE 754 arithmetic).
In a banking system, accumulated rounding errors are unacceptable — even a fraction
of a cent lost per transaction compounds into real financial discrepancies at scale.
`BigDecimal` with a fixed scale (`DECIMAL(19,4)` in the database) avoids this entirely.

## 2. `@Transactional` on every write operation, especially `transfer()`

A money transfer touches two rows (sender and receiver) that must change together or
not at all. Without a transaction boundary, a crash between the two `save()` calls
would leave the sender debited but the receiver never credited — money would simply
vanish. Spring's `@Transactional` ensures the entire method either fully commits or
fully rolls back.

## 3. DTOs everywhere, entities never exposed via the API

Returning JPA entities directly from a controller risks leaking internal fields
(password hashes, lazy-loading proxies causing serialization errors, unintended
exposure of related entities) and tightly couples the API contract to the database
schema. A dedicated `dto.response` layer decouples "what the database looks like"
from "what the API promises to clients."

## 4. Manual mapping instead of MapStruct

For a project this size, hand-written mapper classes are easier to read and debug
than a code-generation library, and make the STEP-by-STEP learning process (this
project's primary goal) more transparent. MapStruct would be a reasonable choice for
a larger production codebase.

## 5. Stateless JWT authentication instead of session-based auth

REST APIs are easiest to scale horizontally when the server holds no session state.
JWTs carry the authenticated user's identity and role inside the token itself, so any
server instance can validate a request without shared session storage. The trade-off
is that a JWT cannot be "revoked" before it expires without additional infrastructure
(a token blocklist) — acceptable for this project's scope, worth revisiting for a
production deployment with strict logout requirements.

## 6. `allowPublicKeyRetrieval=true` / `useSSL=false` for local MySQL

MySQL 8's default `caching_sha2_password` authentication requires an RSA key
exchange that the driver disallows unless explicitly permitted. This is fine for
local development and Docker Compose on a private network, but a production
deployment should use a proper SSL/TLS connection to the database instead.

## 7. Nested-property repository queries (`findByUser_Username`) over custom JPQL where possible

Spring Data JPA can derive most queries directly from a method name, including
queries that traverse a relationship (`Customer.user.username`). This is preferred
over hand-written `@Query` JPQL wherever the derived-method syntax can express the
query cleanly — less code to maintain, and the query is guaranteed to stay in sync
with the entity model at compile time.

## 8. `ddl-auto=update` for this project, not for real production

Auto-updating the schema from entity definitions is convenient during development
and for a learning-focused capstone project, but it is not something a real banking
system would use in production — schema changes should go through reviewed, versioned
migration scripts (Flyway/Liquibase) so every change to a production database is
deliberate and auditable.
