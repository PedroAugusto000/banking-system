# API Contract - Transactions

**Base path:** `/api/transactions`

## Common Information

- **Authentication:** All endpoints require `Bearer {accessToken}`. A missing, malformed, expired, or revoked token returns `401` `UNAUTHORIZED` (see Auth contract).
- **Currency:** All transactions are in `BRL`.
- **Amount:** Monetary value with at most 2 decimal places, minimum `0.01`.
- **Description:** Optional, maximum 255 characters.
- **Path parameters:** `accountId` and `transactionId` must be valid UUIDs.
- **Atomicity:** Balance updates and the transaction record are saved in the same database transaction, and the involved accounts are locked during the operation. If any rule is violated, no balance is changed and no transaction is recorded.
- **Account status rule:** Only accounts with status `ACTIVE` can take part in deposits, withdrawals, and transfers (see Accounts contract).

### Transaction Type Values

| Type | Description |
|---|---|
| `DEPOSIT` | Funds added to an account. `fromAccountId` is `null`. |
| `WITHDRAWAL` | Funds removed from an account. `toAccountId` is `null`. |
| `TRANSFER` | Funds moved between two accounts. Both `fromAccountId` and `toAccountId` are filled. |

### Transaction Status Values

| Status | Description |
|---|---|
| `COMPLETED` | Transaction processed and balances updated. |
| `PENDING` | Pending transaction. |
| `FAILED` | Failed transaction. |

---

## 1. Deposit Funds

**POST `/api/transactions/deposit`**

**Auth:** `Bearer {accessToken}`

### Request Body

```json
{
  "toAccountId": "6ba7b810-9dad-11d1-80b4-00c04fd430c8",
  "amount": 250.00,
  "description": "Salary deposit"
}
```

### Fields Validation

- **toAccountId:**
  - is required.
  - must be a valid UUID format.
- **amount:**
  - is required.
  - must be greater than or equal to `0.01` (positive monetary value).
- **description:**
  - is optional.
  - maximum length 255 characters.

### Behavior

- The destination account is locked, credited with `amount`, and a `DEPOSIT` transaction with status `COMPLETED` is recorded.
- `fromAccountId` is `null` in the transaction.
- The destination account is not required to belong to the authenticated user: any authenticated user can deposit into any `ACTIVE` account.

### Response Body (`201 Created`)

```json
{
  "id": "7ca8c920-adbf-12e2-91c5-11d15fe541d9",
  "fromAccountId": null,
  "toAccountId": "6ba7b810-9dad-11d1-80b4-00c04fd430c8",
  "amount": 250.00,
  "currency": "BRL",
  "type": "DEPOSIT",
  "status": "COMPLETED",
  "description": "Salary deposit",
  "createdAt": "2026-07-07T11:00:00Z"
}
```

### Business Rules Violations

*Checked in this order: `NOT_FOUND` (account), `ACCOUNT_NOT_ACTIVE`.*

| Code | Status | When It Occurs | Title | Response Message |
|---|---|---|---|---|
| `NOT_FOUND` | 404 | The destination account does not exist. | Account not found. | Account not found. |
| `ACCOUNT_NOT_ACTIVE` | 422 | The destination account is `BLOCKED` or `CLOSED`. | Destination account is blocked or closed. | Cannot deposit funds into an inactive or closed account. |

---

## 2. Withdraw Funds

**POST `/api/transactions/withdraw`**

**Auth:** `Bearer {accessToken}`

### Request Body

```json
{
  "fromAccountId": "6ba7b810-9dad-11d1-80b4-00c04fd430c8",
  "amount": 100.00,
  "description": "ATM cash withdrawal"
}
```

### Fields Validation

- **fromAccountId:**
  - is required.
  - must be a valid UUID format.
- **amount:**
  - is required.
  - must be greater than or equal to `0.01` (positive monetary value).
- **description:**
  - is optional.
  - maximum length 255 characters.

### Behavior

- The source account must belong to the authenticated user. An account that does not exist and an account that belongs to another user both return `404` (`Account not found.`).
- The source account is locked, debited by `amount`, and a `WITHDRAWAL` transaction with status `COMPLETED` is recorded.
- A withdrawal of the entire balance is allowed (the amount can be equal to the balance).
- `toAccountId` is `null` in the transaction.

### Response Body (`201 Created`)

```json
{
  "id": "8db9da31-bec0-23f3-a2d6-22e260f652ea",
  "fromAccountId": "6ba7b810-9dad-11d1-80b4-00c04fd430c8",
  "toAccountId": null,
  "amount": 100.00,
  "currency": "BRL",
  "type": "WITHDRAWAL",
  "status": "COMPLETED",
  "description": "ATM cash withdrawal",
  "createdAt": "2026-07-07T11:15:00Z"
}
```

### Business Rules Violations

*Checked in this order: `NOT_FOUND` (account), `ACCOUNT_NOT_ACTIVE`, `INSUFFICIENT_BALANCE`.*

| Code | Status | When It Occurs | Title | Response Message |
|---|---|---|---|---|
| `NOT_FOUND` | 404 | The source account does not exist or belongs to another user. | Account not found. | Account not found. |
| `ACCOUNT_NOT_ACTIVE` | 422 | The source account is `BLOCKED` or `CLOSED`. | Destination account is blocked or closed. | Cannot withdraw funds into an inactive or closed account. |
| `INSUFFICIENT_BALANCE` | 422 | The requested amount is greater than the account balance. | Insufficient balance. | Insufficient balance to complete the transaction. |

---

## 3. Transfer Funds

**POST `/api/transactions/transfer/{accountId}`**

**Auth:** `Bearer {accessToken}`

**Path parameter:** `accountId` is the ID of the source account, which must belong to the authenticated user.

### Request Body

```json
{
  "toAccountNumber": "000987654",
  "amount": 150.00,
  "description": "Payment for services"
}
```

### Fields Validation

- **toAccountNumber:**
  - is required (must not be blank).
- **amount:**
  - is required.
  - must be greater than or equal to `0.01` (positive monetary value).
- **description:**
  - is optional.
  - maximum length 255 characters.

### Behavior

- The destination account is identified by its account number; the source account by the path `accountId`.
- Both accounts are locked, the source is debited and the destination is credited by `amount`, and a `TRANSFER` transaction with status `COMPLETED` is recorded.
- A source account that does not exist or belongs to another user returns `404` (`Account not found.`).
- If the destination account does not exist, or if either account is not `ACTIVE`, the response is `404` (`Destination account unavailable.`). This intentionally does not reveal which condition occurred.

### Response Body (`201 Created`)

```json
{
  "id": "9ec0eb42-cfd1-3404-b3e7-33f3710763fb",
  "fromAccountId": "6ba7b810-9dad-11d1-80b4-00c04fd430c8",
  "toAccountId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "amount": 150.00,
  "currency": "BRL",
  "type": "TRANSFER",
  "status": "COMPLETED",
  "description": "Payment for services",
  "createdAt": "2026-07-07T11:30:00Z"
}
```

### Business Rules Violations

*Checked in this order: `NOT_FOUND` (source), `NOT_FOUND` (destination not found), `SAME_ACCOUNT_TRANSFER`, `NOT_FOUND` (accounts missing after locking), `NOT_FOUND` (not `ACTIVE`), `INSUFFICIENT_BALANCE`.*

| Code | Status | When It Occurs | Title | Response Message |
|---|---|---|---|---|
| `NOT_FOUND` | 404 | The source account does not exist or belongs to another user. Also returned in the exceptional case where an account disappears before being locked. | Account not found. | Account not found. |
| `NOT_FOUND` | 404 | No account has the given `toAccountNumber`, or the source or destination account is not `ACTIVE` (`BLOCKED` or `CLOSED`). | Destination account unavailable. | Destination account unavailable. |
| `SAME_ACCOUNT_TRANSFER` | 422 | The source and destination accounts are the same. | The source and destination accounts cannot be the same. | Cannot transfer funds to the same account. |
| `INSUFFICIENT_BALANCE` | 422 | The source account balance is less than the transfer amount. | Insufficient balance. | Insufficient balance to complete the transaction. |

---

## 4. Get Transaction Details

**GET `/api/transactions/{transactionId}`**

**Auth:** `Bearer {accessToken}`

### Behavior

- Returns the transaction only if the authenticated user owns the source or the destination account. A transaction that does not exist and a transaction that does not involve any of the user's accounts both return `404` (`Transaction not found.`).

### Response Body (`200 OK`)

```json
{
  "id": "9ec0eb42-cfd1-3404-b3e7-33f3710763fb",
  "fromAccountId": "6ba7b810-9dad-11d1-80b4-00c04fd430c8",
  "toAccountId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "amount": 150.00,
  "currency": "BRL",
  "type": "TRANSFER",
  "status": "COMPLETED",
  "description": "Payment for services",
  "createdAt": "2026-07-07T11:30:00Z"
}
```

### Business Rules Violations

| Code | Status | When It Occurs | Title | Response Message |
|---|---|---|---|---|
| `NOT_FOUND` | 404 | The transaction does not exist or does not involve any of the user's accounts. | Transaction not found. | Transaction not found. |

---

## 5. Get Account Statement

**GET `/api/transactions/statement/{accountId}`**

**Auth:** `Bearer {accessToken}`

### Query Parameters

- `page`: zero-based page index (integer, default: `0`).
- `size`: size of the page to be returned (integer, default: `20`).
- `sort`: sort criteria in the format `property,direction` (optional, default: `createdAt,desc`).
- `startDate`: filter transactions created on or after this ISO-8601 timestamp, e.g., `2026-07-01T00:00:00Z` (optional).
- `endDate`: filter transactions created on or before this ISO-8601 timestamp, e.g., `2026-07-31T23:59:59Z` (optional).

### Behavior

- Returns the transactions in which the account is the source or the destination, ordered by `createdAt` descending by default.
- The account must belong to the authenticated user. An account that does not exist and an account that belongs to another user both return `404` (`Account not found.`).
- `startDate` and `endDate` are inclusive and can be used independently or together.

### Response Body (`200 OK`)

```json
{
  "content": [
    {
      "id": "9ec0eb42-cfd1-3404-b3e7-33f3710763fb",
      "fromAccountId": "6ba7b810-9dad-11d1-80b4-00c04fd430c8",
      "toAccountId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
      "amount": 150.00,
      "currency": "BRL",
      "type": "TRANSFER",
      "status": "COMPLETED",
      "description": "Payment for services",
      "createdAt": "2026-07-07T11:30:00.000000Z"
    },
    {
      "id": "7ca8c920-adbf-12e2-91c5-11d15fe541d9",
      "fromAccountId": null,
      "toAccountId": "6ba7b810-9dad-11d1-80b4-00c04fd430c8",
      "amount": 250.00,
      "currency": "BRL",
      "type": "DEPOSIT",
      "status": "COMPLETED",
      "description": "Salary deposit",
      "createdAt": "2026-07-07T11:00:00.000000Z"
    }
  ],
  "empty": false,
  "first": true,
  "last": true,
  "number": 0,
  "numberOfElements": 2,
  "pageable": {
    "offset": 0,
    "pageNumber": 0,
    "pageSize": 20,
    "paged": true,
    "sort": {
      "empty": false,
      "sorted": true,
      "unsorted": false
    },
    "unpaged": false
  },
  "size": 20,
  "sort": {
    "empty": false,
    "sorted": true,
    "unsorted": false
  },
  "totalElements": 2,
  "totalPages": 1
}
```

### Business Rules Violations

*Checked in this order: `INVALID_DATE_RANGE`, `NOT_FOUND`.*

| Code | Status | When It Occurs | Title | Response Message |
|---|---|---|---|---|
| `INVALID_DATE_RANGE` | 400 | `startDate` is after `endDate`. | Invalid date range. | The start date must be before or equal to the end date. |
| `NOT_FOUND` | 404 | The account does not exist or belongs to another user. | Account not found. | Account not found. |
