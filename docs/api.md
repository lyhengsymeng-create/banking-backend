# API Reference

This document describes the HTTP endpoints currently exposed by the controllers in this repository.

## Base URL

Local default:

```text
http://localhost:8081/api/v1
```

Interactive API documentation while the application is running:

- Swagger UI: `http://localhost:8081/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8081/v3/api-docs`

All request and response bodies use JSON unless otherwise noted.

## Authentication

The application uses stateless JWT authentication. Register and login are public. All other endpoints require an authenticated request unless a more specific rule is listed below.

For protected endpoints, send:

```http
Authorization: Bearer <JWT>
```

### Roles

The role enum currently defines `ADMIN`, `STAFF`, and `CUSTOMER`.

| Endpoint | Authorization |
|---|---|
| `POST /auth/register` | Public |
| `POST /auth/login` | Public |
| `POST /admin/staff` | ADMIN only |
| `DELETE /customers/{id}` | ADMIN only |
| All other API endpoints | Authenticated user |

The public registration DTO does not contain a role property. Registration assigns `CUSTOMER` on the server. Staff creation assigns `STAFF` on the server and is restricted to ADMIN.

## Response envelope

Controller success responses use the `ApiResponse<T>` envelope:

```json
{
  "success": true,
  "message": "Operation successful",
  "data": {}
}
```

Application errors handled by `GlobalExceptionHandler` use:

```json
{
  "success": false,
  "message": "A useful error message",
  "data": null
}
```

Validation failures return a field-error map in `data`:

```json
{
  "success": false,
  "message": "Validation failed",
  "data": {
    "email": "Email must be valid"
  }
}
```

Spring Security may handle authentication failures before a controller or `GlobalExceptionHandler` is reached; verify the exact unauthorized response from the running application.

---

## 1. Authentication

### Register

`POST /auth/register`

Access: Public

Creates a user and associated customer profile. The role is assigned by the server as `CUSTOMER`.

Request:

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

Validation:
- `username`: required, 4–30 characters.
- `email`: required and valid email format.
- `password`: required, at least 8 characters.
- `firstName`: required.
- `lastName`: required.
- `phoneNumber` and `address`: optional.

Success: `201 Created`

```json
{
  "success": true,
  "message": " Registration successful",
  "data": {
    "token": "<jwt>",
    "username": "socheata",
    "role": "CUSTOMER"
  }
}
```

### Login

`POST /auth/login`

Access: Public

Request:

```json
{
  "username": "socheata",
  "password": "password123"
}
```

Validation:
- `username`: required.
- `password`: required.

Success: `200 OK`

```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "token": "<jwt>",
    "username": "socheata",
    "role": "CUSTOMER"
  }
}
```

---

## 2. Administration

### Create staff account

`POST /admin/staff`

Access: ADMIN only

Creates a user with the `STAFF` role. The request cannot choose a role.

Request:

```json
{
  "username": "staff01",
  "email": "staff01@example.com",
  "password": "strong-password"
}
```

Validation:
- `username`: required, 4–30 characters.
- `email`: required and valid email format.
- `password`: required, at least 8 characters.

Success: `201 Created`

```json
{
  "success": true,
  "message": "Staff account created successfully",
  "data": {
    "id": 2,
    "username": "staff01",
    "email": "staff01@example.com",
    "role": "STAFF",
    "enabled": true
  }
}
```

A non-ADMIN authenticated caller is forbidden. Duplicate username or email is handled as a conflict by the service/application exception flow.

---

## 3. Customers

All customer endpoints require authentication. Deleting a customer is ADMIN-only.

### Create customer profile

`POST /customers`

Access: Authenticated

Request:

```json
{
  "firstName": "Dara",
  "lastName": "Sok",
  "email": "dara@example.com",
  "phoneNumber": "012345678",
  "address": "Phnom Penh"
}
```

Required fields: `firstName`, `lastName`, and valid `email`. Phone number and address are optional.

Success: `201 Created`

### Get customer by ID

`GET /customers/{id}`

Access: Authenticated

Success: `200 OK`

### List customers

`GET /customers?page=0&size=10&sort=id,asc`

Access: Authenticated

Returns a paginated `PageResponse<CustomerResponse>`. The controller default page size is `10` and default sort is `id`.

Success: `200 OK`

### Update customer

`PUT /customers/{id}`

Access: Authenticated

Uses the same request shape and validation rules as `POST /customers`.

Success: `200 OK`

### Delete customer

`DELETE /customers/{id}`

Access: ADMIN only

Success: `200 OK`

```json
{
  "success": true,
  "message": "Customer deleted",
  "data": null
}
```

---

## 4. Accounts

All account endpoints require authentication.

### Open account

`POST /accounts`

Access: Authenticated

Request:

```json
{
  "customerId": 1,
  "accountType": "SAVINGS"
}
```

Both fields are required. `accountType` must be a value supported by the `AccountType` enum (currently documented in the database reference as `SAVINGS` or `CHECKING`).

Success: `201 Created`

The account number and initial account state are assigned by the application; do not send an account number or balance in this request.

### Get account by ID

`GET /accounts/{id}`

Access: Authenticated

Success: `200 OK`

### Get account by account number

`GET /accounts/number/{accountNumber}`

Access: Authenticated

Success: `200 OK`

### List accounts

`GET /accounts?page=0&size=10&sort=createdAt,desc`

Access: Authenticated

Optional query parameter:
- `status`: account status enum value.

The controller default page size is `10` and default sort is `createdAt`. The current controller does not declare the `type` or `customerId` filters shown in older documentation.

Success: `200 OK`

### Freeze account

`PATCH /accounts/{id}/freeze`

Access: Authenticated

No request body.

Success: `200 OK`

### Activate account

`PATCH /accounts/{id}/activate`

Access: Authenticated

No request body.

Success: `200 OK`

---

## 5. Transactions

All transaction endpoints require authentication.

Monetary request values are represented as JSON numbers and mapped to Java `BigDecimal`. Amounts must be greater than zero.

### Deposit

`POST /transactions/deposit`

Access: Authenticated

Request:

```json
{
  "accountNumber": "ACC0000000001",
  "amount": 100.00,
  "description": "Cash deposit"
}
```

Required: non-blank `accountNumber`, positive `amount`. `description` is optional.

Success: `201 Created`

### Withdraw

`POST /transactions/withdraw`

Access: Authenticated

Request:

```json
{
  "accountNumber": "ACC0000000001",
  "amount": 25.00,
  "description": "Cash withdrawal"
}
```

Required: non-blank `accountNumber`, positive `amount`. `description` is optional.

Success: `201 Created`

Business rules such as insufficient balance and account status are enforced by the service layer. An insufficient-balance exception is mapped to `409 Conflict`.

### Transfer

`POST /transactions/transfer`

Access: Authenticated

Request:

```json
{
  "senderAccountNumber": "ACC0000000001",
  "receiverAccountNumber": "ACC0000000002",
  "amount": 50.00,
  "description": "Transfer"
}
```

Required:
- `senderAccountNumber`: non-blank.
- `receiverAccountNumber`: non-blank.
- `amount`: required and positive.
- `description`: optional.

Success: `201 Created`

The transfer operation is implemented in the service layer and uses a transaction boundary so the related database changes can commit or roll back together.

### Get transaction history by account number

`GET /transactions/account/{accountNumber}`

Access: Authenticated

Returns the transaction history for the supplied account number.

Success: `200 OK`

### List all transactions

`GET /transactions`

Access: Authenticated

**Current implementation note:** This controller currently returns an empty list with the message `Use /account/{accountNumber} instead`. It is not an all-transactions listing endpoint. Use `GET /transactions/account/{accountNumber}` for the implemented account history route.

---

## 6. HTTP status and error handling

The following status mappings are represented in the current global exception handler and controller responses. Exact behavior can also depend on Spring Security filters and framework-level handling.

| Status | Meaning | Current examples |
|---|---|---|
| `200 OK` | Successful read/update/delete or state change | Get customer/account, update customer, freeze/activate account |
| `201 Created` | Resource or transaction created | Register, create staff, create customer, open account, deposit, withdraw, transfer |
| `400 Bad Request` | Invalid request or business operation | DTO validation failure, invalid transaction |
| `401 Unauthorized` | Authentication is missing or invalid | Security authentication failure; invalid login credentials are handled as unauthorized |
| `403 Forbidden` | Authenticated caller lacks permission | Non-ADMIN attempts ADMIN-only action |
| `404 Not Found` | Requested resource does not exist | ResourceNotFoundException |
| `409 Conflict` | Conflict with current resource or business state | Duplicate resource, insufficient balance |
| `500 Internal Server Error` | Unexpected server-side failure | Unhandled exception |

---

## 7. Example workflow

A basic authenticated flow:

1. `POST /auth/register` — create a CUSTOMER user and receive a JWT.
2. Send `Authorization: Bearer <JWT>` on protected requests.
3. `POST /accounts` — open an account for a customer ID.
4. `POST /transactions/deposit` — deposit funds into the account.
5. `POST /accounts` — open another account.
6. `POST /transactions/transfer` — transfer funds between accounts.
7. `GET /transactions/account/{accountNumber}` — inspect account transaction history.

This is an API usage example, not a claim that the project provides a complete real-world banking workflow or production controls.
