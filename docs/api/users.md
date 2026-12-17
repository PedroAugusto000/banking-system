# API Contract - Users

**Base path:** `/api/users`

## Common Information

- **Session invalidation:** The following operations increment the user's `tokenVersion`, which invalidates all previously issued tokens. The client must authenticate again afterwards:
  - Change password
  - Confirm email change
  - Deactivate account

### User Status Values

| Status | Description |
|---|---|
| `PENDING_VERIFICATION` | Account created, waiting for activation code confirmation. |
| `ACTIVE` | Account activated. |
| `INACTIVE` | Account deactivated by the user. |

---

## 1. User Registration

**POST `/api/users`**

**Auth:** Public

### Request Body

```json
{
  "cpf": "12345678901",
  "name": "John Doe",
  "email": "johndoe@example.com",
  "password": "SecurePassword123@"
}
```

### Fields Validation

- **cpf:**
  - is required.
  - must contain exactly 11 numeric digits.
  - must be a valid CPF format.
- **name:**
  - is required.
  - length must be between 3 and 100 characters.
- **email:**
  - is required.
  - must be a valid email format.
- **password:**
  - is required.
  - minimum 8 characters, containing at least one uppercase letter, one lowercase letter, one number, and one special character.

### Behavior

- The user is created with status `PENDING_VERIFICATION` and the password is stored hashed.
- A 6-digit activation code (stored hashed) is sent to the provided email.
- The activation code expires after 15 minutes.
- A new activation code can only be requested after a 60-second cooldown.

### Response Body (`202 Accepted`)

```json
{
  "message": "If the register is possible you'll receive an email with instructions."
}
```

**Note:** This is the only successful response and is also returned when registration is not possible (see "Internal Business Rules" below). This is intentional.

### Internal Business Rules (not exposed in the response)

| Code | When It Occurs | Behavior | What the user receives |
|---|---|---|---|
| `CPF_ALREADY_EXISTS` | The CPF provided is already registered. | No user is created. An alert about the duplicate registration attempt is sent to the email address already associated with the existing user. | `202` + generic response |
| `EMAIL_ALREADY_EXISTS` | The email address provided is already registered. | No user is created. An alert about the duplicate registration attempt is sent to the provided email address. | `202` + generic response |

---

## 2. Account Activation (Confirm Activation Code)

**POST `/api/users/activation`**

**Auth:** Public

### Request Body

```json
{
  "email": "johndoe@email.com",
  "code": "123456"
}
```

### Fields Validation

- **email:**
  - is required.
  - must be a valid email format.
- **code:**
  - is required.
  - must contain exactly 6 numeric digits.

### Behavior

- The user is looked up by `email` and must have status `PENDING_VERIFICATION`.
- The provided `code` is compared against the stored hash.
- The code must not be expired (15 minutes after being issued, see "1. User Registration").
- On success:
  - The user status changes from `PENDING_VERIFICATION` to `ACTIVE`.
  - The activation code is invalidated (single use).
  - `tokenVersion` is not incremented, since no token was issued before activation.
- On failure, no change is made to the user, except for the attempt counter (see below).
  - Attempt limit: after 5 consecutive wrong codes, the current code is invalidated (60-second lockout) and the user must request a new one (subject to the 60-second cooldown).

### Response Body (`200 OK`)

```json
{
  "message": "Account activated successfully."
}
```

### Response Body (`400 Bad Request` — any failure to validate the code)

```json
{
  "title": "Invalid activation code.",
  "status": 400,
  "detail": "The activation code is invalid or expired.",
  "instance": "/api/users/activation",
  "timestamp": "2026-06-30T14:32:10Z",
  "code": "INVALID_ACTIVATION_CODE"
}
```

**Note:** To avoid user enumeration (same rationale as the registration endpoint), the response is identical for every failure case below: unknown email, wrong code, expired code, or account not pending. The distinction is internal only.

### Internal Business Rules (not exposed in the response)

| Code | When It Occurs | Behavior | What the user receives |
|---|---|---|---|
| `NOT_FOUND` | No user exists with the provided email. | Nothing happens. | `400` + generic response |
| `INVALID_CODE` | The code does not match the stored hash. | Failed attempt counter is incremented. | `400` + generic response |
| `CODE_EXPIRED` | The code was issued more than 15 minutes ago. | No status change. User must request a new code. | `400` + generic response |
| `ATTEMPTS_EXCEEDED` | Maximum number of failed attempts reached. | Current code is invalidated. User must request a new one. | `400` + generic response |
| `USER_ALREADY_ACTIVE` | The user status is `ACTIVE`. | Nothing happens. | `400` + generic response |
| `USER_INACTIVE` | The user status is `INACTIVE`. | Nothing happens. Activation is not a reactivation flow. | `400` + generic response |

---

## 3. Resend Activation Code

**POST `/api/users/activation/resend`**

**Auth:** Public

### Request Body

```json
{
  "email": "johndoe@example.com"
}
```

### Fields Validation

- **email:**
  - is required.
  - must be a valid email format.

### Behavior

- The user is looked up by `email` and must have status `PENDING_VERIFICATION`.
- A resend is only allowed after the 60-second cooldown, counted from the issuance of the last activation code (see "1. User Registration").
- On success (all conditions met):
  - A new 6-digit activation code (stored hashed) is generated and sent to the user's email.
  - The previous activation code is invalidated.
  - The new code expires after 15 minutes.
  - The failed attempt counter is reset (see "2. Account Activation").
  - The 60-second cooldown restarts.
- If any condition is not met, no code is generated and no email is sent.
- `tokenVersion` is not incremented, since no token was issued before activation.

### Response Body (`202 Accepted`)

```json
{
  "message": "If the account is pending activation you'll receive an email with a new code."
}
```

**Note:** To avoid user enumeration (same rationale as the registration and activation endpoints), `202` is the only successful response and is also returned when the resend is not possible, including when the cooldown is active. This is intentional. The distinction between cases is internal only.

### Internal Business Rules (not exposed in the response)

| Code | When It Occurs | Behavior | What the user receives |
|---|---|---|---|
| `NOT_FOUND` | No user exists with the provided email. | Nothing happens. No email is sent. | `202` + generic response |
| `USER_ALREADY_ACTIVE` | The user status is `ACTIVE`. | Nothing happens. No email is sent. | `202` + generic response |
| `USER_INACTIVE` | The user status is `INACTIVE`. | Nothing happens. Activation is not a reactivation flow. | `202` + generic response |
| `COOLDOWN_ACTIVE` | The last code was issued less than 60 seconds ago. | Nothing happens. The current code remains valid and the cooldown is not extended. | `202` + generic response |

---

## 4. Get Current User Profile

**GET `/api/users/me`**

**Auth:** `Bearer {accessToken}`

### Response Body (`200 OK`)

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "cpf": "12345678901",
  "name": "John Doe",
  "email": "johndoe@example.com",
  "status": "ACTIVE",
  "createdAt": "2026-07-07T09:54:57Z"
}
```

### Business Rules Violations

| Code | Status | When It Occurs | Title | Response Message |
|---|---|---|---|---|
| `NOT_FOUND` | 404 | Exceptional case: the token is valid, but the user it references no longer exists (e.g., account removed after the token was issued). | User Not Found. | User Not Found. |

---

## 5. Update User Profile

**PUT `/api/users/me`**

**Auth:** `Bearer {accessToken}`

### Request Body

```json
{
  "name": "John Doe Junior"
}
```

### Fields Validation

- **name:**
  - is required.
  - length must be between 3 and 100 characters.

### Behavior

- Only the `name` is updated. CPF and email cannot be changed through this endpoint (see "Change Email").

### Response Body (`200 OK`)

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "cpf": "12345678901",
  "name": "John Doe Junior",
  "email": "johndoe@example.com",
  "status": "ACTIVE",
  "createdAt": "2026-07-07T09:54:57Z"
}
```

### Business Rules Violations

| Code | Status | When It Occurs | Title | Response Message |
|---|---|---|---|---|
| `NOT_FOUND` | 404 | Exceptional case: the token is valid, but the user it references no longer exists (e.g., account removed after the token was issued). | User Not Found. | User Not Found. |

---

## 6. Change Password

**PATCH `/api/users/me/password`**

**Auth:** `Bearer {accessToken}`

### Request Body

```json
{
  "currentPassword": "SecurePassword123@",
  "newPassword": "NewStrongPassword456@"
}
```

### Fields Validation

- **currentPassword:**
  - is required.
- **newPassword:**
  - is required.
  - minimum 8 characters, containing at least one uppercase letter, one lowercase letter, one number, and one special character.
  - must differ from `currentPassword`.

### Behavior

- The new password is stored hashed.
- All active sessions are invalidated (`tokenVersion` is incremented). The client must authenticate again.

### Response Body (`204 No Content`)

No response body.

### Business Rules Violations

*Checked in this order: `INVALID_CURRENT_PASSWORD`, `SAME_PASSWORD`.*

| Code | Status | When It Occurs | Title | Response Message |
|---|---|---|---|---|
| `INVALID_CURRENT_PASSWORD` | 400 | The current password provided does not match the user's password. | Invalid Password. | Current password does not match. |
| `SAME_PASSWORD` | 422 | The new password is the same as the current password. | Same current and new password. | New password cannot be the same as the current password. |
| `NOT_FOUND` | 404 | Exceptional case: the token is valid, but the user it references no longer exists (e.g., account removed after the token was issued). | User Not Found. | User Not Found. |

---

## 7. Change Email - Request

**PATCH `/api/users/me/email`**

**Auth:** `Bearer {accessToken}`

### Request Body

```json
{
  "currentPassword": "SecurePassword123@",
  "newEmail": "john.junior@example.com"
}
```

### Fields Validation

- **currentPassword:**
  - is required.
- **newEmail:**
  - is required.
  - must be valid.
  - must be no longer than 100 characters.

### Behavior

- A 6-digit confirmation code (stored hashed) is sent to the new email address.
- The code expires after 15 minutes.
- The current email is only replaced after the code is confirmed.
- Wrong-password attempts are registered (the failure is persisted even though the request fails). Repeated failures can temporarily block this operation.

### Response Body (`202 Accepted`)

```json
{
  "message": "A code is sent to your email to confirm email change. The current email is only replaced after the code is confirmed."
}
```

### Business Rules Violations

*Checked in this order: block check, `INVALID_CURRENT_PASSWORD`, `SAME_EMAIL`, `EMAIL_ALREADY_IN_USE`.*

| Code | Status | When It Occurs | Title | Response Message |
|---|---|---|---|---|
| `CHANGE_EMAIL_BLOCKED` | 429 | Too many failed attempts; the operation is temporarily blocked. | Too many requests. | Too many email change requests. Try again later. |
| `INVALID_CURRENT_PASSWORD` | 400 | The current password provided does not match the user's password. | Invalid password. | Current password does not match. |
| `SAME_EMAIL` | 422 | The new email is the same as the current email. | Same email. | New email cannot be the same as the current email. |
| `EMAIL_ALREADY_IN_USE` | 409 | The new email is already registered by another user. | Email already in use. | This email is already in use by another account. |
| `NOT_FOUND` | 404 | Exceptional case: the token is valid, but the user it references no longer exists. | User Not Found. | User Not Found. |
| `NOT_FOUND` | 404 | Exceptional case: the user has no security state record. | User Security State Not Found. | User Security State Not Found. |

---

## 8. Change Email - Confirm

**PATCH `/api/users/me/confirm-email`**

**Auth:** `Bearer {accessToken}`

### Request Body

```json
{
  "code": "123456"
}
```

### Fields Validation

- **code:**
  - is required.
  - maximum of 6 characters.

### Behavior

- Validates the code sent to the new email in "Change Email - Request".
- Wrong-code attempts are registered (the failure is persisted even though the request fails). After 5 consecutive failures, the confirmation is blocked for 5 minutes.
- On success:
  - The user's email is replaced by the pending email.
  - The pending email change data is cleared.
  - All active sessions are invalidated (`tokenVersion` is incremented). The client must authenticate again.
  - A security alert is sent to the old email address.

### Response Body (`200 OK`)

```json
{
  "message": "Email changed successfully."
}
```

### Business Rules Violations

*Checked in this order: block check, `NO_PENDING_EMAIL_CHANGE`, `EXPIRED_CODE`, `INVALID_CODE`, `EMAIL_ALREADY_IN_USE`.*

| Code | Status | When It Occurs | Title | Response Message |
|---|---|---|---|---|
| `CHANGE_EMAIL_CONFIRM_BLOCKED` | 429 | Too many wrong codes; the confirmation is temporarily blocked for 5 minutes. | Too many attempts | Too many invalid codes. Try again later. |
| `NO_PENDING_EMAIL_CHANGE` | 422 | There is no pending email change for the user. | No pending change. | There is no pending email change to confirm. |
| `EXPIRED_CODE` | 422 | The code has expired (15 minutes after the request). | Expired code. | The confirmation code has expired. Request a new one. |
| `INVALID_CODE` | 422 | The code provided does not match the one sent. | Invalid Code. | The confirmation code is invalid. |
| `EMAIL_ALREADY_IN_USE` | 409 | The pending email was registered by another user after the change was requested. | Email already in use. | This email is already in use by another account. |
| `NOT_FOUND` | 404 | Exceptional case: the token is valid, but the user it references no longer exists. | User Not Found. | User Not Found. |
| `NOT_FOUND` | 404 | Exceptional case: the user has no security state record. | User Security State Not Found. | User Security State Not Found. |

---

## 9. Deactivate User Account

**DELETE `/api/users/me`**

**Auth:** `Bearer {accessToken}`

### Response Body (`204 No Content`)

No response body.

### Behavior

- This is a logical deactivation: the user status changes to `INACTIVE` and the record is kept.
- All active sessions are invalidated (`tokenVersion` is incremented).
- Only accounts with status `ACTIVE` are considered when checking balances.

### Business Rules Violations

| Code | Status | When It Occurs | Title | Response Message |
|---|---|---|---|---|
| `ACTIVE_ACCOUNTS_EXIST` | 422 | User cannot be deactivated while possessing active bank accounts with balance different from zero (positive or negative). | Active account with balance. | Cannot deactivate user with active accounts containing balance different from zero. |
| `NOT_FOUND` | 404 | Exceptional case: the token is valid, but the user it references no longer exists. | User Not Found. | User Not Found. |
