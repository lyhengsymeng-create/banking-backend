# API Reference

Base URL (local): `http://localhost:8081/api/v1`
Interactive docs: `http://localhost:8081/swagger-ui.html`

All responses are wrapped in a consistent envelope:
```json
{ "success": true, "message": "OK", "data": { } }
```

## Authentication

### `POST /auth/register`
Public. Creates a `User` + `Customer` in one transaction, returns a JWT.

**Request**
```json
{
  "username": "socheata",
  "email": "socheata@example.com",
  "password": "password123",
  "firstName": "Socheata",
  "lastName": "Ly",
  "phoneNumber": "012345678",
  "address": "Phnom Penh"
}
```

**Response** `201 Created`
```json
{ "success": true, "message": "Registration successful",
  "data": { "token": "<jwt>", "username": "socheata", "role": "CUSTOMER" } }
```

### `POST /auth/login`
Public.

**Request**
```json
{ "username": "socheata", "password": "password123" }
```

**Response** `200 OK` — same shape as register.

---

## Customers

All customer endpoints (except delete) require `Authorization: Bearer <token>`.

| Method | Path | Description | Auth |
|---|---|---|---|
| POST | `/customers` | Create a customer profile | Authenticated |
| GET | `/customers/{id}` | Get one customer | Authenticated |
| GET | `/customers?keyword=&page=&size=&sort=` | Paginated, searchable list | Authenticated |
| PUT | `/customers/{id}` | Update profile fields | Authenticated |
| DELETE | `/customers/{id}` | Delete a customer | **ADMIN only** |

---

## Accounts

| Method | Path | Description |
|---|---|---|
| POST | `/accounts` | Open a new account (`{"customerId": 1, "accountType": "SAVINGS"}`) — starts at zero balance, `ACTIVE` |
| GET | `/accounts/{id}` | Get by internal ID |
| GET | `/accounts/number/{accountNumber}` | Get by account number |
| GET | `/accounts?status=&type=&customerId=&page=&size=&sort=` | Paginated, filtered list |
| PATCH | `/accounts/{id}/freeze` | Set status to `FROZEN` |
| PATCH | `/accounts/{id}/activate` | Set status to `ACTIVE` |

---

## Transactions

| Method | Path | Description |
|---|---|---|
| POST | `/transactions/deposit` | `{"accountNumber": "...", "amount": 100, "description": "..."}` |
| POST | `/transactions/withdraw` | Same shape as deposit; fails with `409` if balance insufficient |
| POST | `/transactions/transfer` | `{"senderAccountNumber": "...", "receiverAccountNumber": "...", "amount": 50, "description": "..."}` — atomic |
| GET | `/transactions/account/{accountNumber}` | Full history for one account (sent + received) |

---

## Error Responses

All errors share the same envelope shape:
```json
{ "success": false, "message": "Insufficient balance in account ACC0000000001", "data": null }
```

| HTTP Status | Meaning | Example Trigger |
|---|---|---|
| 400 | Bad Request | Validation failure, same-account transfer, inactive account |
| 401 | Unauthorized | Missing/invalid/expired JWT, wrong login credentials |
| 403 | Forbidden | Authenticated but lacking the required role (e.g. non-ADMIN deleting a customer) |
| 404 | Not Found | Account/Customer/Transaction ID or number does not exist |
| 409 | Conflict | Duplicate email/username, insufficient balance |
| 500 | Internal Server Error | Unexpected/unhandled exception |

## Example End-to-End Flow

```
1. POST /auth/register          → get JWT
2. POST /accounts (with JWT)     → open Account A (starts at 0)
3. POST /transactions/deposit    → fund Account A
4. POST /accounts (with JWT)     → open Account B
5. POST /transactions/transfer   → move money from A to B
6. GET  /transactions/account/{A}→ verify the deposit + transfer both appear
```
