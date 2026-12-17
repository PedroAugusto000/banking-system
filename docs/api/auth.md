# API Contract - Auth

**Base path:** `/api/auth`

## 1. User Authentication

**POST `/api/auth/login`**

**Auth:** Public

### Request Body

```json
{
  "cpf": "12345678901",
  "password": "741esz32Application@"
}
```

### Fields Validation

- **cpf:**
  - is required.
  - must contain exactly 11 digits.
- **password:**
  - is required.

### Response Body (`200 OK`)

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "userId": "550e8400-e29b-41d4-a716-446655440000",
  "expiresIn": 900,
  "refreshExpiresIn": 604800
}
```

### Business Rules Violations

| Code | Status | When It Occurs | Title | Response Message |
|---|---|---|---|---|
| `INVALID_CREDENTIALS` | 401 | CPF not found, password is invalid, or the user is not `ACTIVE` (`INACTIVE` / `PENDING_VERIFICATION`). | Invalid credentials. | Cpf or password invalid. |
| `USER_LOCKED` | 429 | The user reached 5 consecutive failed login attempts and is locked for 15 minutes. | Too many login attempts | Too many failed login attempts. Please try again in {minutes} minutes. |

---

## 2. Refresh Token

**POST `/api/auth/refresh`**

**Auth:** Public

### Request Body

```json
{
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

### Fields Validation

- **refreshToken:**
  - is required.

### Response Body (`200 OK`)

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "userId": "550e8400-e29b-41d4-a716-446655440000",
  "expiresIn": 900,
  "refreshExpiresIn": 604800
}
```

### Business Rules Violations

| Code | Status | When It Occurs | Title | Response Message |
|---|---|---|---|---|
| `INVALID_REFRESH_TOKEN` | 401 | The refresh token is malformed, has an invalid signature, is expired, is not of type `REFRESH`, references a non-existent or non-`ACTIVE` user, or was revoked (`tokenVersion` mismatch). | Invalid refresh token. | Invalid or expired refresh token. |

### Notes

- This endpoint does not revoke previously issued tokens. After a successful call, the old `accessToken` and `refreshToken` remain valid until their own expiration, alongside the newly issued ones.
- Refresh tokens are not rotated: the same refresh token can be used multiple times until it expires.
- Each successful call issues a new `refreshToken` with a fresh expiration (sliding session). Clients should replace the stored refresh token with the new one on every call, so an active user is not logged out after `refreshExpiresIn`.
- Tokens are revoked only when the user's `tokenVersion` changes (logout, password change, email change confirmation, or user deactivation). When that happens, all tokens issued before the change (from every device) stop working at once.
- Refresh fails with `INVALID_REFRESH_TOKEN` if the user is no longer `ACTIVE`, even if the token has not expired.

---

## 3. User Logout

**POST `/api/auth/logout`**

**Auth:** `Bearer {accessToken}`

### Response Body (`204 No Content`)

No response body.

### Business Rules Violations

| Code | Status | When It Occurs | Title | Response Message |
|---|---|---|---|---|
| `INVALID_ACCESS_TOKEN` | 401 | The access token is missing, malformed, expired, revoked, or references a user that no longer exists. | Invalid access token. | Invalid or expired access token. |
