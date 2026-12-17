# Authentication and Authorization

## 1. Overview

| Item | Value |
|---|---|
| Mechanism | Stateless authentication with JWT (HMAC-SHA256) |
| Credentials | CPF + password (BCrypt hash) |
| Access Token | Valid for **15 minutes** (`900` s) |
| Refresh Token | Valid for **7 days** (`604800` s) |
| Transport | `Authorization: Bearer {accessToken}` header |
| Session | Stateless (no server-side session, CSRF disabled) |
| Signing secret | Property `jwt.secret`, overridable by the `JWT_SECRET` environment variable |

---

## 2. Authentication

Authentication is the process of verifying **who the user is**. Endpoints: `POST /api/auth/login`, `POST /api/auth/refresh` and `POST /api/auth/logout` (see the *API Contract - Auth* section for full request/response details).

### 2.1 Login flow

1. The client sends `cpf` and `password` to `POST /api/auth/login`.
2. The system looks up the user by CPF. If it does not exist, it responds `401 INVALID_CREDENTIALS`.
3. The system checks whether the user is currently locked. If so, it responds `429 USER_LOCKED` **even if the credentials are correct**.
4. The system validates the password and checks that the user status is `ACTIVE`.
5. If validation fails, the failed-attempts counter is incremented. On the 5th consecutive failure the user is locked for 15 minutes and `429 USER_LOCKED` is returned. Otherwise, `401 INVALID_CREDENTIALS` is returned.
6. If validation succeeds, the failed-attempts counter is reset.
7. The system generates an Access Token (15 minutes) and a Refresh Token (7 days) and returns them.
8. The client sends the Access Token on every protected request.

**Request**

```json
POST /api/auth/login

{
  "cpf": "12345678901",
  "password": "741esz32Application@"
}
```

**Response `200 OK`**

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "userId": "550e8400-e29b-41d4-a716-446655440000",
  "expiresIn": 900,
  "refreshExpiresIn": 604800
}
```

**Using the Access Token**

```http
GET /api/... HTTP/1.1
Authorization: Bearer {accessToken}
```

### 2.2 Request validation

| Field | Rules | Error message |
|---|---|---|
| `cpf` | Required; exactly 11 digits | `CPF is required.` / `CPF must contain exactly 11 digits` |
| `password` | Required (not blank) | `Password is required.` |

> The password **complexity** policy (section 5) is not checked on login, only that the field is present.

### 2.3 Login security rules

| Rule | Behavior |
|---|---|
| Active users only | Only users with status `ACTIVE` can authenticate. `INACTIVE` and `PENDING_VERIFICATION` users receive the same `401 INVALID_CREDENTIALS` as a wrong password. |
| Lock policy | **5 consecutive failed attempts** lock the user for **15 minutes**. |
| What counts as a failure | Wrong password, or a correct password for a non-`ACTIVE` user. |
| The 5th failure | The attempt that reaches the limit already responds `429 USER_LOCKED` (not `401`). |
| While locked | Every login attempt responds `429`, even with correct credentials. |
| `Retry-After` header | Returned with the `429`, in **seconds** until the lock expires (minimum `1`). |
| Message minutes | `{minutes}` is the remaining time rounded **up** to whole minutes (minimum `1`). |
| Counter reset | Reset to zero on a successful login, and on the first attempt after an expired lock. |
| Unknown CPF | Responds `401 INVALID_CREDENTIALS`; no counter or lock is created. |
| Lock state | Stored in a separate security-state record (`failedLoginAttempts`, `lockedUntil`), keyed by user id. |

### 2.4 Login errors

| Code | Status | When it occurs | Title | Message |
|---|---|---|---|---|
| *(validation)* | 400 | `cpf` or `password` missing/invalid | Validation error | One or more fields are invalid. |
| `INVALID_CREDENTIALS` | 401 | CPF not found, wrong password, or user not `ACTIVE` | Invalid credentials. | Cpf or password invalid. |
| `USER_LOCKED` | 429 | 5 consecutive failures reached, or login attempted while locked | Too many login attempts | Too many failed login attempts. Please try again in {minutes} minutes. |

**Response `429 Too Many Requests`**

```http
HTTP/1.1 429 Too Many Requests
Retry-After: 900
```

```json
{
  "title": "Too many login attempts",
  "status": 429,
  "detail": "Too many failed login attempts. Please try again in 15 minutes.",
  "instance": "/api/auth/login",
  "timestamp": "2026-07-07T09:54:57Z",
  "code": "USER_LOCKED"
}
```

---

## 3. Tokens

### 3.1 Structure

Both tokens are JWTs signed with HMAC-SHA256 and contain the same claims, differing in `type` and expiration.

| Claim | Description |
|---|---|
| `sub` | User id (UUID) |
| `type` | `ACCESS` or `REFRESH` |
| `tokenVersion` | User's token version at issue time (used for revocation) |
| `iat` | Issued-at (epoch seconds) |
| `exp` | Expiration (epoch seconds) |

```json
{
  "sub": "550e8400-e29b-41d4-a716-446655440000",
  "type": "ACCESS",
  "tokenVersion": 0,
  "iat": 1783418097,
  "exp": 1783418997
}
```

A token can only be used for its own purpose: a `REFRESH` token is rejected as a Bearer token on protected endpoints, and an `ACCESS` token is rejected by `/api/auth/refresh`.

### 3.2 Request authentication (every protected request)

On each request carrying `Authorization: Bearer {token}`, the system:

1. Verifies the signature and expiration.
2. Checks that `type` is `ACCESS`.
3. Loads the user by `sub` from the database.
4. Checks that the user status is `ACTIVE`.
5. Checks that the token's `tokenVersion` equals the user's current `tokenVersion`.

If any step fails, the request is treated as unauthenticated and the API responds `401 UNAUTHORIZED` (see section 4.3). Since the user is loaded on every request, revocation takes effect **immediately**.

### 3.3 Refresh

```json
POST /api/auth/refresh

{
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

**Response `200 OK`**

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "userId": "550e8400-e29b-41d4-a716-446655440000",
  "expiresIn": 900,
  "refreshExpiresIn": 604800
}
```

The refresh token is rejected with `401 INVALID_REFRESH_TOKEN` when it is malformed, has an invalid signature, is expired, is not of type `REFRESH`, references a non-existent or non-`ACTIVE` user, or has a `tokenVersion` that no longer matches the user's.

**Behavior**

- **Sliding session:** each successful call issues a new Access Token **and** a new Refresh Token with a fresh 7-day expiration. Clients should replace the stored refresh token on every call.
- **No rotation:** the previous tokens are **not** revoked. The old Access Token and Refresh Token remain valid until their own expiration, alongside the new ones, and the same Refresh Token can be reused until it expires.
- **Status check:** refresh fails if the user is no longer `ACTIVE`, even if the token has not expired.
- **Lock state:** refresh does not check the login lock; the lock only affects `POST /api/auth/login`.

### 3.4 Logout and revocation

`POST /api/auth/logout` (requires a valid Access Token) responds `204 No Content` and increments the user's `tokenVersion`.

Revocation works through `tokenVersion`: when it changes, **every** Access and Refresh Token issued before the change, on **all devices**, stops working at once. A single token cannot be revoked individually.

> Login and refresh never revoke previous tokens; only logout changes `tokenVersion`.

---

## 4. Authorization

Authorization defines **what an authenticated user can access**.

### 4.1 Model

- Every authenticated user receives a single authority: `ROLE_USER`.
- There is currently **no role or permission differentiation** between users.
- Method-level security (`@PreAuthorize`) is enabled in the application and can be used when finer-grained rules are needed.

### 4.2 Endpoint access

| Endpoint | Access |
|---|---|
| `POST /api/auth/login` | Public |
| `POST /api/auth/refresh` | Public |
| `/api/users` (user registration) | Public |
| `/api/users/activation` | Public |
| `/api/users/activation/resend` | Public |
| `POST /api/auth/logout` | Authenticated |
| Any other endpoint | Authenticated (valid Access Token required) |

### 4.3 Authentication and authorization errors

| Code | Status | When it occurs | Title | Message |
|---|---|---|---|---|
| `UNAUTHORIZED` | 401 | Token missing, malformed, expired, revoked (`tokenVersion` mismatch), of the wrong type, or user not found/not `ACTIVE` | Unauthorized | Full authentication is required to access this resource. |
| `ACCESS_DENIED` | 403 | Authenticated user lacks permission for the action | Access denied due to insufficient permissions. | You don't have permission to perform this action. |

```json
{
  "title": "Unauthorized",
  "status": 401,
  "detail": "Full authentication is required to access this resource.",
  "instance": "/api/auth/logout",
  "timestamp": "2026-07-07T09:54:57Z",
  "code": "UNAUTHORIZED"
}
```

---

## 5. Password policy

Applies wherever the `@ValidPassword` constraint is used (e.g., user registration):

- Between **8 and 32** characters.
- At least **1 uppercase** letter, **1 lowercase** letter and **1 number**.
- At least **1 special character**: ``! @ # $ % ^ & * ( ) _ + - = [ ] { } ; ' : " \ | , . < > / ? ` ~``
- Stored only as a **BCrypt** hash.

---

# API Contract - General

- All endpoints are prefixed with `/api`.
- Requests and responses use `application/json`.
- All timestamps follow ISO-8601 in UTC with timezone designator, e.g. `2026-07-07T09:54:57Z`.

## Error payloads

| Field | Description |
|---|---|
| `title` | Short and generic summary of the error type. |
| `status` | HTTP status code. |
| `detail` | Specific description of the error. |
| `instance` | Path of the request that generated the error. |
| `timestamp` | Date and time when the error occurred. |
| `errors[]` | Field-level details (`field` + `message`). Present **only** in validation errors. |
| `code` | Code identifying the error or business rule violation. Present in every error **except** validation errors. |

### Validation errors (`400`)

```json
{
  "title": "Validation error",
  "status": 400,
  "detail": "One or more fields are invalid.",
  "instance": "/api/auth/login",
  "timestamp": "2026-07-07T09:54:57Z",
  "errors": [
    {
      "field": "cpf",
      "message": "CPF must contain exactly 11 digits"
    },
    {
      "field": "password",
      "message": "Password is required."
    }
  ]
}
```

The same format is used when an enum field receives an invalid value. The message lists the accepted values:

```json
{
  "field": "status",
  "message": "Invalid value. Accepted values: [ACTIVE, INACTIVE]"
}
```

### Business rule violations and other errors

```json
{
  "title": "Insufficient balance",
  "status": 422,
  "detail": "Insufficient balance to complete the transaction.",
  "instance": "/api/transactions",
  "timestamp": "2026-07-07T09:54:57Z",
  "code": "INSUFFICIENT_BALANCE"
}
```

## Generic errors

| Code | Status | When it occurs | Title | Message |
|---|---|---|---|---|
| *(validation)* | 400 | Bean validation fails on the request body | Validation error | One or more fields are invalid. |
| `MALFORMED_REQUEST` | 400 | Request body is missing or malformed JSON | Malformed request. | Request body is missing or malformed. |
| `INVALID_PARAMETER` | 400 | A request parameter is missing or has an invalid type/value | Invalid parameter. | A request parameter is missing or has an invalid value. |
| `UNAUTHORIZED` | 401 | Missing or invalid Access Token | Unauthorized | Full authentication is required to access this resource. |
| `ACCESS_DENIED` | 403 | Insufficient permissions | Access denied due to insufficient permissions. | You don't have permission to perform this action. |
| `NOT_FOUND` | 404 | Route/resource does not exist | Not found. | The requested resource was not found. |
| `METHOD_NOT_ALLOWED` | 405 | HTTP method not supported by the endpoint | Method not allowed. | HTTP method is not supported for this endpoint. |
| `UNSUPPORTED_MEDIA_TYPE` | 415 | `Content-Type` not supported | Unsupported media type. | Content-Type is not supported. |
| `INTERNAL_ERROR` | 500 | Unexpected or unhandled exception (bug, infrastructure failure, etc.) | Internal Server Error. | An unexpected error occurred. Please try again later. |

> Business rule violations of each module (e.g., `INVALID_CREDENTIALS`, `USER_LOCKED`, `INVALID_REFRESH_TOKEN`) are documented in the contract of their respective module.