Authentication and Authorization

Authentication - JWT: The process of verifying who the user is
(identity) using JWT (JSON Web Token).

Login flow:

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td style="text-align: left;"><p><strong>POST
/api/auth/login</strong></p>
<p><strong>Body:</strong></p>
<p>{</p>
<p><strong>"cpf": "08004204112",</strong></p>
<p><strong>"password": "password123"</strong></p>
<p>}</p>
<p><strong>Response 200:</strong></p>
<p>{</p>
<p><strong>"accessToken":
"eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",</strong></p>
<p><strong>"refreshToken":
"eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",</strong></p>
<p><strong>"userId":</strong>
<strong>"550e8400-e29b-41d4-a716-446655440000",</strong></p>
<p><strong>"expiresIn":</strong> <strong>900,</strong></p>
<p><strong>"refreshExpiresIn": 604800</strong></p>
<p>}</p></td>
</tr>
</tbody>
</table>

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td><p>1. The user sends the cpf and password fields;</p>
<p>2. The system validates the credentials against the database;</p>
<p>3. The system generates an Access Token (JWT), valid for 15
minutes;</p>
<p>4. The system generates a Refresh Token (JWT), valid for 7 days;</p>
<p>5. The system returns the Access Token and Refresh Token to the
user;</p>
<p>6. The user uses the Access Token in the request headers:
Authorization: Bearer {accessToken}.</p></td>
</tr>
</tbody>
</table>

**Login security rules:**

\- Only users with status \`ACTIVE\` can authenticate. \`INACTIVE\` and
\`PENDING_VERIFICATION\` users receive the same \`INVALID_CREDENTIALS\`
response as a wrong password, to avoid exposing which CPFs are
registered;

\- Lock policy: 5 consecutive failed attempts \> locked for 15 minutes;

\- While locked, the request is rejected with \`429\` even if the
credentials are correct;

\- The \`Retry-After\` header (in seconds) is returned together with the
\`429\` response.

API Contract - General

\- All timestamps follow ISO-8601 in UTC with timezone designator, e.g.
\`2026-07-07T09:54:57Z\`;

\- All endpoints are prefixed with \`/api\`.

\- <u>Error Response Payloads:</u>

- **title**: Short and generic summary of the error type.

- **status**: HTTP status code.

- **detail**: Specific description of the error.

- **instance**: Endpoint or resource that generated the error.

- **timestamp**: Date and time when the error occurred.

- **errors\[\]**: Provides details about validation errors, including
  the field and an associated message. This field is only present when a
  validation error occurs.

- **code**: A specific code identifying the business rule violation.

<!-- -->

- **General Payload for Validations Errors:**

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td><p>{</p>
<p><strong>"title": "Validation error",</strong></p>
<p><strong>"status": 400,</strong></p>
<p><strong>"detail": "One or more fields are invalid.",</strong></p>
<p><strong>"instance": "/user",</strong></p>
<p><strong>"timestamp": "2026-06-30T14:32:10Z",</strong></p>
<p><strong>"errors":</strong> [</p>
<p>{</p>
<p><strong>"field": "name",</strong></p>
<p><strong>"message": "Name is required."</strong></p>
<p>},</p>
<p>{</p>
<p><strong>"field": "email",</strong></p>
<p><strong>"message": "Email is not valid."</strong></p>
<p>}</p>
<p>]</p>
<p>}</p></td>
</tr>
</tbody>
</table>

- **General Payload for Business Rule Violations:**

<table style="width:96%;">
<colgroup>
<col style="width: 96%" />
</colgroup>
<tbody>
<tr>
<td><p>{</p>
<p><strong>"title": "Insufficient balance",</strong></p>
<p><strong>"status": 422,</strong></p>
<p><strong>"detail": "Insufficient balance to complete the
transaction.",</strong></p>
<p><strong>"instance": "/transaction",</strong></p>
<p><strong>"timestamp": "2026-06-30T14:32:10Z",</strong></p>
<p><strong>"code": "INSUFFICIENT_BALANCE"</strong></p>
<p>}</p></td>
</tr>
</tbody>
</table>

- **HTTP 500: Internal Server Error**

|  |  |  |  |  |
|----|----|----|----|----|
| **Code** | **Status** | **When It Occurs** | **Title** | **Response Message** |
| INTERNAL_ERROR | 500 | An unexpected or unhandled exception occurs (bug, infrastructure failure, unhandled NullPointerException, etc.) | Internal Server Error. | An unexpected error occurred. Please try again later. |