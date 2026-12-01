API Contract - Users

**\#. Common Information:**

**Session invalidation:** the following operations increment the user's
‘tokenVersion’, which invalidates all previously issued tokens. The
client must authenticate again afterwards:

\- Change password

\- Confirm email change

\- Deactivate account

**<u>User status values:</u>**

|  |  |
|----|----|
| ***Status*** | ***Description*** |
| PENDING_VERIFICATION | Account created, waiting for activation code confirmation. |
| ACTIVE | Account activated. |
| INACTIVE | Account deactivated by the user. |

**Base path:** api/users

**1. User Registration:**

**POST /api/users**

**Auth:** Public

**Request Body:**

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td><p>{</p>
<p><strong>"cpf": "12345678901",</strong></p>
<p><strong>"name":</strong> <strong>"John Doe",</strong></p>
<p><strong>"email": "johndoe@example.com",</strong></p>
<p><strong>"password": "SecurePassword123@"</strong></p>
<p>}</p></td>
</tr>
</tbody>
</table>

**Fields validation:**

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

  - minimum 8 characters, containing at least one uppercase letter, one
    lowercase letter, one number, and one special character.

**Behavior:**

- The user is created with status ‘PENDING_VERIFICATION’ and the
  password is stored hashed.

- A 6-digit activation code (stored hashed) is sent to the provided
  email.

- The activation code expires after 15 minutes.

- A new activation code can only be requested after a 60-second
  cooldown.

**Response Body 202 Accepted:**

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td><p>{</p>
<p><strong>"message":</strong> <strong>"If the register is possible
you'll receive an email with instructions."</strong></p>
<p>}</p></td>
</tr>
</tbody>
</table>

**Note:** This is the only successful response and is also returned when
registration is not possible (see “Internal Business Rules” below). This
is intentional.

**Internal Business Rules (not exposed in the response):**

|  |  |  |  |
|----|----|----|----|
| **Code** | **When It Occurs** | **Behavior** | **What the user receives** |
| CPF_ALREADY_EXISTS | The CPF provided is already registered. | No user is created. An alert about the duplicate registration attempt is sent to the email address already associated with the existing. | 202 + generic response |
| EMAIL_ALREADY_EXISTS | The email address provided is already registered. | No user is created. No user is created. An alert about the duplicate registration attempt is sent to the provided email address. | 202 + generic response |

**2. Account Activation (Confirm Activation Code):**

**POST /api/users/activation**

**Auth:** Public

**Request Body:**

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td><p>{</p>
<p><strong>"email": "johndoe@email.com",</strong></p>
<p><strong>"code":</strong> <strong>"123456"</strong></p>
<p>}</p></td>
</tr>
</tbody>
</table>

**Fields validation:**

- **email:**

  - is required.

  - must be a valid email format.

- **code:**

  - is required.

  - must contain exactly 6 numeric digits.

**Behavior:**

- The user is looked up by 'email' and must have status
  'PENDING_VERIFICATION'.

- The provided 'code' is compared against the stored hash.

- The code must not be expired (15 minutes after being issued, see "1.
  User Registration").

- On success:

  - The user status changes from 'PENDING_VERIFICATION' to 'ACTIVE'.

  - The activation code is invalidated (single use).

  - 'tokenVersion is not incremented, since no token was issued before
    activation.

- On failure, no change is made to the user, except for the attempt
  counter (see below).

  - Attempt limit: after N consecutive wrong codes (suggestion: 5), the
    current code is invalidated and the user must request a new one
    (subject to the 60-second cooldown).

**Response Body 200 Ok:**

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td><p>{</p>
<p><strong>"message":</strong> <strong>"Account activated
successfully."</strong></p>
<p>}</p></td>
</tr>
</tbody>
</table>

**Response Body 400 Bad Request (any failure to validate the code):**

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td><p>{</p>
<p>"title": "Invalid activation code.",</p>
<p>"status": 400,</p>
<p>"detail": "The activation code is invalid or expired.",</p>
<p>"instance": "/users/activation",</p>
<p>"timestamp": "2026-06-30T14:32:10Z",</p>
<p>"code": "INVALID_ACTIVATION_CODE"</p>
<p>}</p></td>
</tr>
</tbody>
</table>

**Note:** To avoid user enumeration (same rationale as the registration
endpoint), the response is identical for every failure case below:
unknown email, wrong code, expired code, or account not pending. The
distinction is internal only.

**Internal Business Rules (not exposed in the response):**

|  |  |  |  |
|----|----|----|----|
| **Code** | **When It Occurs** | **Behavior** | **What the user receives** |
| NOT_FOUND | No user exists with the provided email. | Nothing happens. | 400 + generic response |
| INVALID_CODE | The code does not match the stored hash. | Failed attempt counter is incremented. | 400 + generic response |
| CODE_EXPIRED | The code was issued more than 15 minutes ago. | No status change. User must request a new code. | 400 + generic response |
| ATTEMPTS_EXCEEDED | Maximum number of failed attempts reached. | Current code is invalidated. User must request a new one. | 429 + message for the exceeded attempts |
| USER_ALREADY_ACTIVE | The user status is ‘ACTIVE’. | Nothing happens. | 400 + generic response |
| USER_INACTIVE | The user status is ‘INACTIVE’. | Nothing happens. Activation is not a reactivation flow. | 400 + generic response |

**3. …**

**POST /api/users/activation**

**Auth:** Public

**Request Body:**

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td><p>{</p>
<p><strong>"email": "johndoe@email.com",</strong></p>
<p><strong>"code":</strong> <strong>"123456"</strong></p>
<p>}</p></td>
</tr>
</tbody>
</table>

**Fields validation:**

- **email:**

  - is required.

  - must be a valid email format.

- **code:**

  - is required.

  - must contain exactly 6 numeric digits.

**Behavior:**

- The user is looked up by 'email' and must have status
  'PENDING_VERIFICATION'.

- The provided 'code' is compared against the stored hash.

- The code must not be expired (15 minutes after being issued, see "1.
  User Registration").

- On success:

  - The user status changes from 'PENDING_VERIFICATION' to 'ACTIVE'.

  - The activation code is invalidated (single use).

  - 'tokenVersion is not incremented, since no token was issued before
    activation.

- On failure, no change is made to the user, except for the attempt
  counter (see below).

  - Attempt limit: after N consecutive wrong codes (suggestion: 5), the
    current code is invalidated and the user must request a new one
    (subject to the 60-second cooldown).

**Response Body 200 Ok:**

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td><p>{</p>
<p><strong>"message":</strong> <strong>"Account activated
successfully."</strong></p>
<p>}</p></td>
</tr>
</tbody>
</table>

**Response Body 400 Bad Request (any failure to validate the code):**

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td><p>{</p>
<p>"title": "Invalid activation code.",</p>
<p>"status": 400,</p>
<p>"detail": "The activation code is invalid or expired.",</p>
<p>"instance": "/users/activation",</p>
<p>"timestamp": "2026-06-30T14:32:10Z",</p>
<p>"code": "INVALID_ACTIVATION_CODE"</p>
<p>}</p></td>
</tr>
</tbody>
</table>

**Note:** To avoid user enumeration (same rationale as the registration
endpoint), the response is identical for every failure case below:
unknown email, wrong code, expired code, or account not pending. The
distinction is internal only.

**Internal Business Rules (not exposed in the response):**

|  |  |  |  |
|----|----|----|----|
| **Code** | **When It Occurs** | **Behavior** | **What the user receives** |
| NOT_FOUND | No user exists with the provided email. | Nothing happens. | 400 + generic response |
| INVALID_CODE | The code does not match the stored hash. | Failed attempt counter is incremented. | 400 + generic response |
| CODE_EXPIRED | The code was issued more than 15 minutes ago. | No status change. User must request a new code. | 400 + generic response |
| ATTEMPTS_EXCEEDED | Maximum number of failed attempts reached. | Current code is invalidated. User must request a new one. | 429 + message for the exceeded attempts |
| USER_ALREADY_ACTIVE | The user status is ‘ACTIVE’. | Nothing happens. | 400 + generic response |
| USER_INACTIVE | The user status is ‘INACTIVE’. | Nothing happens. Activation is not a reactivation flow. | 400 + generic response |

**4. Get Current User Profile:**

**GET /api/users/me**

**Auth:** Bearer {accessToken}

**Response Body 200 OK:**

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td><p>{</p>
<p><strong>"id":</strong>
<strong>"550e8400-e29b-41d4-a716-446655440000",</strong></p>
<p><strong>"cpf":</strong> <strong>"12345678901",</strong></p>
<p><strong>"name": "John Doe",</strong></p>
<p><strong>"email": "johndoe@example.com",</strong></p>
<p><strong>"status":</strong> <strong>"ACTIVE",</strong></p>
<p><strong>"createdAt": "2026-07-07T09:54:57Z"</strong></p>
<p>}</p></td>
</tr>
</tbody>
</table>

**Business Rules Violations:**

|  |  |  |  |  |
|----|----|----|----|----|
| **Code** | **Status** | **When It Occurs** | **Title** | **Response Message** |
| NOT_FOUND | 404 | Exceptional case: the token is valid, but the user it references no longer exists (e.g., account removed after the token was issued). | User Not Found | User not found. |

**5. Update User Profile:**

**PUT /api/users/me**

**Auth:** Bearer {accessToken}

**Request Body:**

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td><p>{</p>
<p><strong>"name": "John Doe Junior"</strong></p>
<p>}</p></td>
</tr>
</tbody>
</table>

**Fields validation:**

- **name:**

  - is required.

  - length must be between 3 and 100 characters.

**Behavior:** only the ‘name’ is updated. CPF and email cannot be
changed through this endpoint (see "Change Email").

**Response Body 200 OK:**

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td><p>{</p>
<p><strong>"id":</strong>
<strong>"550e8400-e29b-41d4-a716-446655440000",</strong></p>
<p><strong>"cpf":</strong> <strong>"12345678901",</strong></p>
<p><strong>"name": "John Doe",</strong></p>
<p><strong>"email": "johndoe@example.com",</strong></p>
<p><strong>"status":</strong> <strong>"ACTIVE",</strong></p>
<p><strong>"createdAt": "2026-07-07T09:54:57Z"</strong></p>
<p>}</p></td>
</tr>
</tbody>
</table>

**Business Rules Violations:**

|  |  |  |  |  |
|----|----|----|----|----|
| **Code** | **Status** | **When It Occurs** | **Title** | **Response Message** |
| NOT_FOUND | 404 | Exceptional case: the token is valid, but the user it references no longer exists (e.g., account removed after the token was issued). | User Not Found | User not found. |

**6. Change Password:**

**PATCH /api/users/me/password**

**Auth:** Bearer {accessToken}

**Request Body:**

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td><p>{</p>
<p><strong>"currentPassword": "SecurePassword123@",</strong></p>
<p><strong>"newPassword": "NewStrongPassword456@"</strong></p>
<p>}</p></td>
</tr>
</tbody>
</table>

**Fields validation:**

- **currentPassword:**

  - is required.

- **newPassword:**

  - is required.

  - minimum 8 characters, containing at least one uppercase letter, one
    lowercase letter, one number, and one special character.

  - must differ from currentPassword.

**Behavior:**

- The new password is stored hashed.

- All active sessions are invalidated (‘tokenVersion’ is incremented).
  The client must authenticate again.

**Response Body 204 No Content:**

**Business Rules Violations:**

**Checked in this order: INVALID_CURRENT_PASSWORD, SAME_PASSWORD.\***

|  |  |  |  |  |
|----|----|----|----|----|
| **Code** | **Status** | **When It Occurs** | **Title** | **Response Message** |
| INVALID_CURRENT_PASSWORD | 400 | The current password provided does not match the user's password. | Invalid Password. | Current password does not match. |
| SAME_PASSWORD | 422 | The new password is the same as the current password. | Same current and new password. | New password cannot be the same as the current password. |
| NOT_FOUND | 404 | Exceptional case: the token is valid, but the user it references no longer exists (e.g., account removed after the token was issued). | User Not Found. | User Not found. |

**7. Change Email - Request:**

**PATCH /api/users/me/email**

**Auth:** Bearer {accessToken}

**Request Body:**

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td><p>{</p>
<p><strong>"currentPassword": "SecurePassword123@",</strong></p>
<p><strong>"newEmail": "john.junior@example.com"</strong></p>
<p>}</p></td>
</tr>
</tbody>
</table>

**Fields validation:**

- **currentPassword:**

  - is required.

- **newEmail:**

  - is required.

  - must be valid.

  - must be no longer than 100 characters.

**Behavior:**

- A 6-digit confirmation code (stored hashed) is sent to the new email
  address.

- The code expires after 15 minutes.

- The current email is only replaced after the code is confirmed.

- Wrong-password attempts are registered (the failure is persisted even
  though the request fails). Repeated failures can temporarily block
  this operation.

**Response Body 202 Accepted:**

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td><p>{</p>
<p><strong>"message":</strong> <strong>"A code is sent to your email to
confirm email change. The current email is only replaced after the code
is confirmed."</strong></p>
<p>}</p></td>
</tr>
</tbody>
</table>

**Business Rules Violations:**

***Checked in this order:** block check, INVALID_CURRENT_PASSWORD,
SAME_EMAIL, EMAIL_ALREADY_IN_USE.*

|  |  |  |  |  |
|----|----|----|----|----|
| **Code** | **Status** | **When It Occurs** | **Title** | **Response Message** |
| CHANGE_EMAIL_BLOCKED | 429 | Too many failed attempts; the operation is temporarily blocked. | Too many request. | Too many change requests. Try again later. |
| INVALID_CURRENT_PASSWORD | 400 | The current password provided does not match the user's password. | Invalid password. | Current password does not match. |
| SAME_EMAIL | 422 | The new email is the same as the current email. | Same email. | New email cannot be the same as the current email. |
| EMAIL_ALREADY_IN_USE | 409 | The new email is already registered by another user. | Email already in use. | This email is already in use by another account. |
| NOT_FOUND | 404 | Exceptional case: the token is valid, but the user it references no longer exists. | User Not Found. | User Not Found. |
| NOT_FOUND | 404 | Exceptional case: the user has no security state record. | User Security State Not Found. | User Security State Not Found. |

**8. Change Email - Confirm:**

**PATCH /api/users/me/confirm-email**

**Auth:** Bearer {accessToken}

**Request Body:**

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td><p>{</p>
<p><strong>"code": "123456"</strong></p>
<p>}</p></td>
</tr>
</tbody>
</table>

**Fields validation:**

- **code:**

  - is required.

  - maximum of 6 characters

**Behavior:**

- Validates the code sent to the new email in "Change Email - Request".

- Wrong-code attempts are registered (the failure is persisted even
  though the request fails). After 5 consecutive failures, the
  confirmation is blocked for 5 minutes.

- On success:

  - The user's email is replaced by the pending email.

  - The pending email change data is cleared.

  - All active sessions are invalidated (\`tokenVersion\` is
    incremented). The client must authenticate again.

  - A security alert is sent to the old email address.

**Response Body 200 Ok:**

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td><p>{</p>
<p><strong>"message":</strong> <strong>"Email changed
successfully."</strong></p>
<p>}</p></td>
</tr>
</tbody>
</table>

**Business Rules Violations:**

***Checked in this order:** block check, NO_PENDING_EMAIL_CHANGE,
EXPIRED_CODE, INVALID_CODE, EMAIL_ALREADY_IN_USE.*

|  |  |  |  |  |
|----|----|----|----|----|
| **Code** | **Status** | **When It Occurs** | **Title** | **Response Message** |
| CHANGE_EMAIL_CONFIRM_BLOCKED | 429 | Too many wrong codes; the confirmation is temporarily blocked for 5 minutes. | Too many attempts. | Too many attempts. Try again later. |
| NO_PENDING_EMAIL_CHANGE | 422 | There is no pending email change for the user. | No pending change. | There is no pending email change to confirm. |
| EXPIRED_CODE | 422 | The code has expired (15 minutes after the request). | Expired code. | The confirmation code has expired. Request a new one. |
| INVALID_CODE | 422 | The code provided does not match the one sent. | Invalid Code. | The confirmation code is invalid. |
| EMAIL_ALREADY_IN_USE | 409 | The pending email was registered by another user after the change was requested. | Email already in use. | This email is already in use by another account. |
| NOT_FOUND | 404 | Exceptional case: the token is valid, but the user it references no longer exists. | User Not Found. | User Not Found. |
| NOT_FOUND | 404 | Exceptional case: the user has no security state record. | User Security State Not Found. | User Security State Not Found. |

**9. Deactivate User Account:**

**DELETE /api/users/me**

**Auth:** Bearer {accessToken}

**Response Body 204 No Content:**

**Behavior:**

- This is a logical deactivation: the user status changes to ‘INACTIVE’
  and the record is kept.

- All active sessions are invalidated (‘tokenVersion’ is incremented).

- Only accounts with status ‘ACTIVE’ are considered when checking
  balances.

**Business Rules Violations:**

|  |  |  |  |  |
|----|----|----|----|----|
| **Code** | **Status** | **When It Occurs** | **Title** | **Response Message** |
| ACTIVE_ACCOUNTS_EXIST | 422 | User cannot be deactivated while possessing active bank accounts with balance different from zero (positive or negative). | Active account with balance. | Cannot deactivate user with active accounts containing balance different from zero. |
| NOT_FOUND | 404 | Exceptional case: the token is valid, but the user it references no longer exists. | User Not Found. | User Not Found. |