# Package Organization

**Base package:** `io.gitlab.pedroaugusto000.bankingsystem`

The project follows a domain-first (*package by feature*) modular architecture, where each business domain groups its own layers (`controller`, `service`, `repository`, `model`, `dto`, `exception`). In addition to the business domains, there are two cross-cutting packages: `application` (application-wide infrastructure, configuration, and error handling) and `common` (reusable components and utilities shared across domains).

## Overview

```text
io.gitlab.pedroaugusto000.bankingsystem
├── BankingsystemApplication        # Main application entry point (@SpringBootApplication)
├── application                     # Cross-cutting infrastructure and global configuration
├── common                          # Shared components and utilities across domains
├── auth                            # Authentication, JWT, password validation, and access control
├── user                            # User registration, activation, profile, credentials, and deactivation
├── account                         # Bank account creation, queries, balance, and closure
└── transaction                     # Deposits, withdrawals, transfers, transaction details, and statements
```

---

## 1. `application` — Shared Infrastructure

Centralizes global Spring configurations, standardized HTTP error handling, email/notification delivery, and shared API DTOs and base exceptions.

| Subpackage | Classes | Responsibility |
|---|---|---|
| `config` | `ClockConfig`, `JpaAuditingConfig` | Global `Clock` (UTC) bean and JPA auditing setup (`@CreatedDate`, `@LastModifiedDate`). |
| `dto` | `CodeRequestDTO`, `ErrorResponseDTO`, `ErrorValidationDTO`, `FieldErrorDTO`, `MessageResponseDTO` | Shared code-verification request DTO and standardized success, error, and field-validation response DTOs. |
| `email` | `EmailService`, `EmailServiceImpl` | Email-sending abstraction and synchronous implementation using `JavaMailSender`. |
| `exception` | `BusinessException`, `ResourceNotFoundException`, `SendEmailException` | Reusable base exceptions for business rules, missing resources, and email-delivery failures. |
| `handler` | `GlobalExceptionHandler` | `@RestControllerAdvice` translating business, validation, optimistic locking, and HTTP exceptions into `ErrorResponseDTO` / `ErrorValidationDTO`. |
| `notification` | `NotificationService`, `NotificationServiceImpl` | Composes and sends transactional email notifications (account activation, email change, security alerts, and account closure). |
| `security` | `SecurityConfig` | Spring Security filter chain (stateless sessions, CSRF disabled, public vs. authenticated routes, BCrypt `PasswordEncoder`, and `AuthenticationManager`). |
| `seeder` | `DevDataSeeder` | Seeds initial development users under the `dev` profile via `CommandLineRunner`. |

---

## 2. `common` — Shared Models and Utilities

Web-independent components reused by multiple business domains.

| Subpackage | Classes | Responsibility |
|---|---|---|
| `model` | `AttemptLimiter` | `@Embeddable` helper tracking failed attempts, cooldowns, and temporary lockouts (`attempts`, `blockedUntil`), used by `UserSecurityState` and `AccountSecurityState`. |
| `util` | `HashUtils` | SHA-256 hex hashing utility (`generateTokenHash`) for verification codes. |

---

## 3. `auth` — Authentication and Authorization

Handles login, session renewal (refresh token), logout, JWT generation/validation, and Spring Security integration.

| Subpackage | Classes | Responsibility |
|---|---|---|
| `controller` | `AuthController` | Endpoints under `/api/auth`: `/login`, `/refresh`, and `/logout`. |
| `dto` | `LoginRequestDTO`, `LoginResponseDTO`, `RefreshRequestDTO`, `RefreshResponseDTO` | Request and response contracts for login and token refresh. |
| `exception` | `InvalidAccessTokenException`, `InvalidCredentialsException`, `InvalidRefreshTokenException`, `UserLockedException` | Authentication, invalid token, and failed-attempt lockout exceptions. |
| `security` | `CustomAccessDeniedHandler`, `CustomAuthenticationEntryPoint`, `CustomUserDetails`, `CustomUserDetailsService` | Adapts `User` to `UserDetails`, loads users by CPF/ID, and renders JSON `401`/`403` responses. |
| `security.filter` | `JwtAuthFilter` | `OncePerRequestFilter` validating JWTs (`type = ACCESS`), `ACTIVE` status, and matching `tokenVersion`. |
| `service` | `AuthService`, `JwtService` | Login lockout policy, HMAC-SHA256 token issuance/verification, token refresh, and session invalidation. |
| `validation` | `ValidPassword`, `PasswordValidator` | Bean Validation annotation and validator enforcing password complexity rules. |

---

## 4. `user` — User Management

Manages the full user lifecycle: registration, code-based activation, profile retrieval/update, password and email changes, and logical deactivation.

| Subpackage | Classes | Responsibility |
|---|---|---|
| `controller` | `UserController` | Endpoints under `/api/users` (registration, activation, code resend, and `/me` operations). |
| `dto` | `EmailRequestDTO`, `UserActivateAccountDTO`, `UserChangeEmailDTO`, `UserChangePasswordDTO`, `UserRequestDTO`, `UserResponseDTO`, `UserUpdateDTO`, `VerificationCodeEmailChangeDTO` | Input/output contracts for user operations (including email lowercasing where applicable). |
| `exception` | `ActiveAccountWithBalanceException`, `ChangeEmailBlockedException`, `ChangeEmailConfirmBlockedException`, `EmailAlreadyInUseException`, `ExpiredCodeException`, `InvalidActivationCodeException`, `InvalidCodeEmailChangeException`, `InvalidCurrentPasswordException`, `NoPendingEmailChangeException`, `SameEmailException`, `SamePasswordException` | Business-rule exceptions for activation, credentials, email-change, and deactivation flows. |
| `model` | `User`, `UserSecurityState` | Core user entity (`tokenVersion`, status, profile data) and security state (verification code hashes, cooldowns, and limiters). |
| `model.enums` | `Status` | User lifecycle statuses (`PENDING_VERIFICATION`, `ACTIVE`, `INACTIVE`). |
| `repository` | `UserRepository`, `SecurityStateRepository` | JPA persistence and pessimistic-locking (`FOR UPDATE`) queries for users and security states. |
| `service` | `UserRegistrationService`, `UserService` | Transactional orchestration for user workflows; `UserRegistrationService` isolates duplicate-registration constraint handling. |

---

## 5. `account` — Bank Accounts

Manages bank account creation (`CHECKING` / `SAVING`), listing, detail and balance queries, and two-step code-verified account closure.

| Subpackage | Classes | Responsibility |
|---|---|---|
| `controller` | `AccountController` | Endpoints under `/api/accounts` (creation, listing, details, balance, `closure-request`, and `closure-confirmation`). |
| `dto` | `AccountRequestDTO`, `AccountResponseDTO`, `BalanceResponseDTO`, `ClosureAccountResponseDTO` | Contracts for account creation, account details, balance inquiry, and closure confirmation. |
| `exception` | `AccountAlreadyClosedException`, `AccountHasBalanceException`, `AccountTypeAlreadyExistException`, `ClosureAccountBlockedException`, `ExpiredClosureCodeException`, `InvalidClosureCodeException`, `NoPendingClosureException` | Enforces active-type uniqueness, zero-balance/non-closed closure rules, and closure-code validation/lockouts. |
| `model` | `Account`, `AccountSecurityState` | Account entity (9-digit account number, balance, `@Version` optimistic lock, `deposit`/`withdraw`/`closeAccount`) and closure security state. |
| `model.enums` | `AccountStatus`, `AccountType` | Account statuses (`ACTIVE`, `CLOSED`) and types (`CHECKING`, `SAVING`). |
| `repository` | `AccountRepository`, `AccountSecurityStateRepository` | User-scoped queries, account-number uniqueness checks, and pessimistic locks (`findByIdForUpdate`, `findByIdAndUserIdForUpdate`, `findAllByIdForUpdate`). |
| `service` | `AccountRegistrationService`, `AccountService` | Account creation (handling `uk_account_user_type_active` conflicts), queries, and two-step closure flow. |

---

## 6. `transaction` — Financial Transactions

Executes financial operations with transactional consistency and provides transaction history and paginated statements.

| Subpackage | Classes | Responsibility |
|---|---|---|
| `controller` | `TransactionController` | Endpoints under `/api/transactions` (`deposit`, `withdraw`, `transfer/{accountId}`, transaction details, and `statement/{accountId}`). |
| `dto` | `DepositRequestDTO`, `TransactionResponseDTO`, `TransferFundRequestDTO`, `WithdrawRequestDTO` | Contracts for deposits, withdrawals, transfers, and transaction responses (normalizing monetary scale to 2 decimal places). |
| `exception` | `AccountNotActiveException`, `ConcurrentTransactionException`, `InsufficientBalanceException`, `InvalidDateRangeException`, `SameAccountTransferException` | Business-rule exceptions for inactive accounts, insufficient funds, self-transfers, concurrency conflicts, and invalid statement date ranges. |
| `model` | `Transaction` | Immutable financial record (`fromAccountId`, `toAccountId`, `amount`, `currency`, `type`, `status`, `description`, `createdAt`). |
| `model.enums` | `TransactionStatus`, `TransactionType` | Transaction statuses (`PENDING`, `COMPLETED`, `FAILED`) and types (`DEPOSIT`, `WITHDRAWAL`, `TRANSFER`). |
| `repository` | `TransactionRepository` | JPA persistence, participant-scoped lookup, and `JpaSpecificationExecutor` support. |
| `repository.specs` | `TransactionSpecification` | Dynamic JPA `Specification` predicates for filtering statements by involved account and date range (`startDate`, `endDate`). |
| `service` | `TransactionService` | Transactional deposit, withdrawal, transfer (deadlock-safe locking ordered by account `id`), details lookup, and paginated statement queries. |
