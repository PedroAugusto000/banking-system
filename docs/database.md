Database

***ER Diagram:***
[<u>erd-banking-system.pdf</u>](https://drive.google.com/file/d/1xbmykv8OCDsegr1mAMDxDpNNU1pUaDkK/view?usp=sharing)

**\> Conventions:**

- all IDs are UUID;

- all timestamps use Instant (UTC, TIMESTAMPTZ in the database);

- monetary values use BigDecimal mapped to NUMERIC(19,2);

- Column names in the database are snake_case;

- the entity fields below are camelCase.

**<u>1. User (users)</u>**

- id (UUID, PK, default gen_random_uuid())

- cpf (String, VARCHAR(11), unique, not null, digits only, 11
  characters)

- name (String, VARCHAR(150), not null)

- email (String, VARCHAR(100), unique, not null)

- password (String, VARCHAR(100), not null, hash)

- status (enum user_status, not null, default PENDING_VERIFICATION)

- createdAt (Instant, not null, default CURRENT_TIMESTAMP)

- updatedAt (Instant, not null, default CURRENT_TIMESTAMP)

- tokenVersion (Integer, not null, default 0)

***UserStatus:***

|  |  |
|:--:|:--:|
| **Status** | **Meaning** |
| ACTIVE | User is verified and allowed to authenticate. |
| INACTIVE | User was deactivated (by an admin or by the user). Cannot authenticate. |
| PENDING_VERIFICATION | Registration is not yet confirmed. Cannot authenticate. |

**<u>Table UserSecurityState (user_security_state)</u>**

PK = FK to users.id (ON DELETE CASCADE).

- userId (UUID, PK/FK)

- updatedAt (Instant, nullable)

**Login**

- failedLoginAttempts (Integer, not null, default 0)

- lockedUntil (Instant, nullable)

**User registration**

- verificationCodeHash (String, VARCHAR(100), nullable)

- verificationCodeExpiresAt (Instant, nullable)

- verificationResendAvailableAt (Instant, nullable)

**Account activation**

- failedActivationAccountAttempts (Integer, not null, default 0)

- activationAccountBlockedUntil (Instant, nullable)

**Email change**

- changeEmailVerificationCodeHash (String, VARCHAR(100), nullable)

- pendingEmailChange (String, VARCHAR(100), nullable)

- changeEmailVerificationCodeExpiresAt (Instant, nullable)

- changeEmailRequestAttempts (Integer, not null, default 0)

- changeEmailBlockedUntil (Instant, nullable)

- changeEmailConfirmAttempts (Integer, not null, default 0)

- changeEmailConfirmBlockedUntil (Instant, nullable)

**<u>2. Account (account)</u>**

- id (UUID, PK, default gen_random_uuid())

- userId (UUID, FK → users.id, not null, indexed: idx_account_user_id)

- accountNumber (String, VARCHAR(9), unique, not null)

- accountType (enum account_type: CHECKING, SAVING, not null)

- balance (BigDecimal, NUMERIC(19,2), not null, default 0.00, CHECK
  (balance \>= 0))

- status (enum account_status: ACTIVE, BLOCKED, CLOSED, not null,
  default ACTIVE)

- version (Long, BIGINT, not null, default 0, @Version for optimistic
  locking)

- createdAt (Instant, not null, default CURRENT_TIMESTAMP)

- updatedAt (Instant, nullable)

**<u>Table AccountSecurityState (account_security_state)</u>**

PK = FK to account.id (ON DELETE CASCADE).

- accountId (UUID, PK/FK)

- codeHashClosureRequest (String, VARCHAR(100), nullable)

- codeClosureRequestExpiresAt (Instant, nullable)

- closureConfirmAttempts (Integer, not null, default 0)

- closureRequestBlockedUntil (Instant, nullable)

- closureConfirmBlockedUntil (Instant, nullable)

- createdAt (Instant, nullable)

**<u>3. Transaction (transactions)</u>**

- id (UUID, PK, default gen_random_uuid())

- fromAccountId (UUID, FK → account.id, nullable)

- toAccountId (UUID, FK → account.id, nullable)

- amount (BigDecimal, NUMERIC(19,2), not null, CHECK (amount \> 0))

- currency (String, VARCHAR(5), ISO 4217, not null, default "BRL")

- transactionType (enum transaction_type: TRANSFER, DEPOSIT, WITHDRAWAL,
  not null)

- transactionStatus (enum transaction_status: PENDING, COMPLETED,
  FAILED, not null)

- description (String, VARCHAR(255), nullable)

- createdAt (Instant, not null, default CURRENT_TIMESTAMP)

|            |                   |                 |
|:----------:|:-----------------:|:---------------:|
|  **Type**  | **fromAccountId** | **toAccountId** |
|  TRANSFER  |     required      |    required     |
|  DEPOSIT   |       null        |    required     |
| WITHDRAWAL |     required      |      null       |