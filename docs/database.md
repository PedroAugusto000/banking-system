# Database

## ER Diagram

![ER Diagram of the Banking System](assets/erd-banking-system.svg)

## Conventions

- All IDs are `UUID`.
- All timestamps use `Instant` (UTC, `TIMESTAMPTZ` in the database).
- Monetary values use `BigDecimal` mapped to `NUMERIC(19,2)`.
- Column names in the database are `snake_case`.
- Entity fields below are written in `camelCase`.

---

## 1. User (`users`)

| Field        | Type      | Constraints                                       |
|--------------|-----------|---------------------------------------------------|
| `id`         | UUID      | PK, default `gen_random_uuid()`                   |
| `cpf`        | String    | `VARCHAR(11)`, unique, not null, digits only, 11 characters |
| `name`       | String    | `VARCHAR(150)`, not null                          |
| `email`      | String    | `VARCHAR(100)`, unique, not null                  |
| `password`   | String    | `VARCHAR(100)`, not null, stored as hash          |
| `status`     | Enum      | `user_status`, not null, default `PENDING_VERIFICATION` |
| `createdAt`  | Instant   | not null, default `CURRENT_TIMESTAMP`             |
| `updatedAt`  | Instant   | not null, default `CURRENT_TIMESTAMP`             |
| `tokenVersion` | Integer | not null, default `0`                             |

### UserStatus

| Status                 | Meaning                                                                  |
|------------------------|--------------------------------------------------------------------------|
| `ACTIVE`               | User is verified and allowed to authenticate.                            |
| `INACTIVE`             | User was deactivated (by an admin or by the user). Cannot authenticate.  |
| `PENDING_VERIFICATION` | Registration is not yet confirmed. Cannot authenticate.                  |

### UserSecurityState (`user_security_state`)

Holds the security-related state of a user (login lock, activation and email change flows).

PK = FK to `users.id` (`ON DELETE CASCADE`).

| Field        | Type    | Constraints  |
|--------------|---------|--------------|
| `userId`     | UUID    | PK / FK      |
| `updatedAt`  | Instant | nullable     |

**Login**

| Field                | Type    | Constraints              |
|----------------------|---------|--------------------------|
| `failedLoginAttempts`| Integer | not null, default `0`    |
| `lockedUntil`        | Instant | nullable                 |

**User registration**

| Field                           | Type    | Constraints            |
|---------------------------------|---------|------------------------|
| `verificationCodeHash`          | String  | `VARCHAR(100)`, nullable |
| `verificationCodeExpiresAt`     | Instant | nullable               |
| `verificationResendAvailableAt` | Instant | nullable               |

**Account activation**

| Field                             | Type    | Constraints           |
|-----------------------------------|---------|-----------------------|
| `failedActivationAccountAttempts` | Integer | not null, default `0` |
| `activationAccountBlockedUntil`   | Instant | nullable              |

**Email change**

| Field                                 | Type    | Constraints              |
|---------------------------------------|---------|--------------------------|
| `changeEmailVerificationCodeHash`     | String  | `VARCHAR(100)`, nullable |
| `pendingEmailChange`                  | String  | `VARCHAR(100)`, nullable |
| `changeEmailVerificationCodeExpiresAt`| Instant | nullable                 |
| `changeEmailRequestAttempts`          | Integer | not null, default `0`    |
| `changeEmailBlockedUntil`             | Instant | nullable                 |
| `changeEmailConfirmAttempts`          | Integer | not null, default `0`    |
| `changeEmailConfirmBlockedUntil`      | Instant | nullable                 |

---

## 2. Account (`account`)

| Field           | Type       | Constraints                                                      |
|-----------------|------------|------------------------------------------------------------------|
| `id`            | UUID       | PK, default `gen_random_uuid()`                                  |
| `userId`        | UUID       | FK → `users.id`, not null, indexed (`idx_account_user_id`)       |
| `accountNumber` | String     | `VARCHAR(9)`, unique, not null                                   |
| `accountType`   | Enum       | `account_type` (`CHECKING`, `SAVING`), not null                  |
| `balance`       | BigDecimal | `NUMERIC(19,2)`, not null, default `0.00`, `CHECK (balance >= 0)`|
| `status`        | Enum       | `account_status` (`ACTIVE`, `BLOCKED`, `CLOSED`), not null, default `ACTIVE` |
| `version`       | Long       | `BIGINT`, not null, default `0`, `@Version` (optimistic locking) |
| `createdAt`     | Instant    | not null, default `CURRENT_TIMESTAMP`                            |
| `updatedAt`     | Instant    | nullable                                                         |

### AccountSecurityState (`account_security_state`)

Holds the state of the account closure flow.

PK = FK to `account.id` (`ON DELETE CASCADE`).

| Field                         | Type    | Constraints              |
|-------------------------------|---------|--------------------------|
| `accountId`                   | UUID    | PK / FK                  |
| `codeHashClosureRequest`      | String  | `VARCHAR(100)`, nullable |
| `codeClosureRequestExpiresAt` | Instant | nullable                 |
| `closureConfirmAttempts`      | Integer | not null, default `0`    |
| `closureRequestBlockedUntil`  | Instant | nullable                 |
| `closureConfirmBlockedUntil`  | Instant | nullable                 |
| `createdAt`                   | Instant | nullable                 |

---

## 3. Transaction (`transactions`)

| Field               | Type       | Constraints                                                        |
|---------------------|------------|--------------------------------------------------------------------|
| `id`                | UUID       | PK, default `gen_random_uuid()`                                    |
| `fromAccountId`     | UUID       | FK → `account.id`, nullable                                        |
| `toAccountId`       | UUID       | FK → `account.id`, nullable                                        |
| `amount`            | BigDecimal | `NUMERIC(19,2)`, not null, `CHECK (amount > 0)`                    |
| `currency`          | String     | `VARCHAR(5)`, ISO 4217, not null, default `"BRL"`                  |
| `transactionType`   | Enum       | `transaction_type` (`TRANSFER`, `DEPOSIT`, `WITHDRAWAL`), not null |
| `transactionStatus` | Enum       | `transaction_status` (`PENDING`, `COMPLETED`, `FAILED`), not null  |
| `description`       | String     | `VARCHAR(255)`, nullable                                           |
| `createdAt`         | Instant    | not null, default `CURRENT_TIMESTAMP`                              |

### Account fields by transaction type

| Type         | `fromAccountId` | `toAccountId` |
|--------------|:---------------:|:-------------:|
| `TRANSFER`   | required        | required      |
| `DEPOSIT`    | null            | required      |
| `WITHDRAWAL` | required        | null          |