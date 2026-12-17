# User

## 1. User Registration

```mermaid
flowchart TD
    subgraph CTRL["UserController"]
        A(["POST /api/users (public, permitAll)<br/>UserRequestDTO<br/>email lowercased by the DTO"]) --> A1{"Body readable and<br/>Content-Type supported?"}
        A1 -- No --> A2(["400 MALFORMED_REQUEST<br/>or 415 UNSUPPORTED_MEDIA_TYPE"])
        A1 -- Yes --> B{"@Valid passes?"}
        B -- No --> B1(["400 Validation error<br/>ErrorValidationDTO with field errors"])
        B -- Yes --> C["userRegistrationService.create(dto)"]
    end

    subgraph REG["UserRegistrationService (no transaction)"]
        D["try: userService.create(dto)"]
        X["catch DataIntegrityViolationException<br/>userService.handleDuplicateRegistration(dto)<br/>(readOnly transaction)"]
        X1["notifyIfDuplicate(dto, email)<br/>sends duplicate alert if email or CPF exists"]
        X --> X1
    end

    subgraph SVC["UserService.create (@Transactional)"]
        S1{"Email already exists?<br/>notifyIfDuplicate: existsByEmail"}
        S1 -- Yes --> S2["Send duplicate alert<br/>to the email"]
        S1 -- No --> S3{"CPF already exists?<br/>notifyIfDuplicate: findByCpf"}
        S3 -- Yes --> S4["Send duplicate alert<br/>to the existing user's email"]
        S3 -- No --> S5{"CPF exists? (second findByCpf)<br/>redundant with notifyIfDuplicate"}
        S5 -- Yes --> S6["Send duplicate alert<br/>to the existing user's email"]
        S5 -- No --> S7["Create User (status PENDING_VERIFICATION)<br/>passwordEncoder.encode(password)"]
        S7 --> S8["userRepository.saveAndFlush(user)"]
        S8 --> S9["Generate 6-digit code<br/>RANDOM.nextInt"]
        S9 --> S10["HashUtils.generateTokenHash(code)"]
        S10 --> S11["new UserSecurityState(user)<br/>startActivationVerification(hash, now)<br/>code TTL 15 min, resend cooldown 60s"]
        S11 --> S12["securityStateRepository.save"]
        S12 --> S13["Send activation email<br/>with plain-text code"]
        RET["return GENERIC_RESPONSE"]
        S2 --> RET
        S4 --> RET
        S6 --> RET
        S13 --> RET
    end

    C --> D
    D --> S1
    S8 -. unique violation, rollback .-> X
    RET --> Z(["202 Accepted<br/>body: GENERIC_RESPONSE"])
    X1 --> Z

    EM["SendEmailException<br/>500 SEND_EMAIL_ERROR<br/>transaction rolled back, user not created<br/>not caught by the catch above"]
    S2 & S4 & S6 & S13 -. mail failure .-> EM
    X1 -. mail failure .-> EM

    N1["NOTE: emails are sent synchronously (JavaMailSender)<br/>inside the transaction. No @Async or after-commit hook<br/>in the code that was shared"]
    N1 -.-> S13

    classDef err fill:#fdd,stroke:#c33,color:#600;
    classDef note fill:#e3f2fd,stroke:#1e88e5,color:#0d3c61;
    class A2,B1,EM err;
    class N1 note;
```

## 2. Account Activation

```mermaid
flowchart TD
    subgraph CTRL["UserController"]
        A(["POST /api/users/activation (public, permitAll)<br/>UserActivateAccountDTO<br/>email lowercased by the DTO, code = 6 digits"]) --> A1{"Body readable and<br/>Content-Type supported?"}
        A1 -- No --> A2(["400 MALFORMED_REQUEST<br/>or 415 UNSUPPORTED_MEDIA_TYPE"])
        A1 -- Yes --> B{"@Valid passes?"}
        B -- No --> B1(["400 Validation error<br/>ErrorValidationDTO with field errors"])
        B -- Yes --> C["userService.activateUserAccount(dto)"]
    end

    subgraph SVC["UserService.activateUserAccount (@Transactional, noRollbackFor InvalidActivationCodeException)"]
        S1{"User found by email?<br/>findByEmail"}
        S1 -- No --> E1
        S1 -- Yes --> S2{"Status is PENDING_VERIFICATION?"}
        S2 -- No --> E1
        S2 -- Yes --> S3{"Security state found?<br/>findByIdForUpdate (lock)"}
        S3 -- No --> E1
        S3 -- Yes --> S4{"Activation blocked?<br/>assertActivationAccountNotBlocked(now)"}
        S4 -- Yes --> E1
        S4 -- No --> S5{"Code expired or<br/>no stored code/hash?"}
        S5 -- Yes --> E1
        S5 -- No --> S6["Hash the provided code<br/>HashUtils.generateTokenHash"]
        S6 --> S7{"Hash matches stored hash?<br/>MessageDigest.isEqual (constant time)"}
        S7 -- No --> S8["registerActivationAccountFailure(now)<br/>persisted because of noRollbackFor<br/>5th failure: 60s lockout and code hash set to null<br/>(user needs a new code)"]
        S8 --> E1
        S7 -- Yes --> S9["user.activate()<br/>status = ACTIVE"]
        S9 --> S10["securityState.clearActivationUserAccount()<br/>resets attempts, clears code hash and expiry"]
        S10 --> S11["return MessageResponseDTO<br/>Account activated successfully."]
        E1["throw InvalidActivationCodeException<br/>400 INVALID_ACTIVATION_CODE<br/>same response for every failure, including lockout"]
    end

    C --> S1
    S11 --> Z(["200 OK"])

    classDef err fill:#fdd,stroke:#c33,color:#600;
    class A2,B1,E1 err;
```

## 3a. Change Email (request)

```mermaid
flowchart TD
    subgraph CTRL["UserController"]
        A(["PATCH /api/users/me/email<br/>UserChangeEmailDTO<br/>email lowercased by the DTO"]) --> A1{"Authenticated?<br/>JwtAuthFilter: type = ACCESS,<br/>status = ACTIVE and<br/>tokenVersion == User.tokenVersion"}
        A1 -- No --> A2(["401 UNAUTHORIZED via CustomAuthenticationEntryPoint<br/>ErrorResponseDTO (code: UNAUTHORIZED)"])
        A1 -- Yes --> A3{"Body readable and<br/>Content-Type supported?"}
        A3 -- No --> A4(["400 MALFORMED_REQUEST<br/>or 415 UNSUPPORTED_MEDIA_TYPE"])
        A3 -- Yes --> B{"@Valid passes?"}
        B -- No --> B1(["400 Validation error<br/>ErrorValidationDTO with field errors"])
        B -- Yes --> C["userService.changeEmail(dto, userDetails.getId())"]
    end

    subgraph SVC["UserService.changeEmail (@Transactional, noRollbackFor InvalidCurrentPasswordException)"]
        S1{"User found?<br/>findUserOrElseThrow"}
        S1 -- No --> E0
        S1 -- Yes --> S2{"Security state found?<br/>findByIdForUpdate (lock)"}
        S2 -- No --> E0
        S2 -- Yes --> S3{"Request blocked?<br/>assertChangeEmailNotBlocked(now)<br/>5-min lockout after 5 wrong passwords<br/>or 3-min cooldown after a successful request"}
        S3 -- Yes --> E4
        S3 -- No --> S4{"Current password matches?<br/>passwordEncoder.matches"}
        S4 -- No --> S5["registerChangeEmailRequestFailure(now)<br/>persisted because of noRollbackFor"]
        S5 --> E1["throw InvalidCurrentPasswordException<br/>400 INVALID_CURRENT_PASSWORD"]
        S4 -- Yes --> S6{"New email equals current email?"}
        S6 -- Yes --> E2["throw SameEmailException<br/>422 SAME_EMAIL"]
        S6 -- No --> S7{"New email already in use?<br/>existsByEmail"}
        S7 -- Yes --> E3["throw EmailAlreadyInUseException<br/>409 EMAIL_ALREADY_IN_USE"]
        S7 -- No --> S8["Generate 6-digit code<br/>and hash it"]
        S8 --> S9["startEmailChange(newEmail, hash, now + 15 min)<br/>resets confirm attempts"]
        S9 --> S10["registerChangeEmailRequestSuccess(now)<br/>resets attempts and starts the 3-min cooldown"]
        S10 --> S11["Send code email to the NEW email"]
        S11 --> S12["return MessageResponseDTO<br/>A code is sent to your email..."]
        E0["throw ResourceNotFoundException<br/>404 NOT_FOUND<br/>User or User Security State not found"]
        E4["throw ChangeEmailBlockedException(blockedUntil)<br/>429 CHANGE_EMAIL_BLOCKED (ErrorResponseDTO)<br/>handled by BusinessException handler (no Retry-After header)"]
    end

    C --> S1
    S12 --> Z(["202 Accepted<br/>current email is NOT changed yet"])

    EM["SendEmailException<br/>500 SEND_EMAIL_ERROR<br/>transaction rolled back: pending change and cooldown are NOT saved"]
    S11 -. mail failure .-> EM

    N1["NOTE: email is sent synchronously inside the transaction,<br/>while the security state row is locked (FOR UPDATE)"]
    N1 -.-> S11

    classDef err fill:#fdd,stroke:#c33,color:#600;
    classDef note fill:#e3f2fd,stroke:#1e88e5,color:#0d3c61;
    class A2,A4,B1,E0,E1,E2,E3,E4,EM err;
    class N1 note;
```

## 3b. Change Email (confirmation)

```mermaid
flowchart TD
    subgraph CTRL["UserController"]
        A(["PATCH /api/users/me/confirm-email<br/>VerificationCodeEmailChangeDTO"]) --> A1{"Authenticated?<br/>JwtAuthFilter: type = ACCESS,<br/>status = ACTIVE and<br/>tokenVersion == User.tokenVersion"}
        A1 -- No --> A2(["401 UNAUTHORIZED via CustomAuthenticationEntryPoint<br/>ErrorResponseDTO (code: UNAUTHORIZED)"])
        A1 -- Yes --> A3{"Body readable and<br/>Content-Type supported?"}
        A3 -- No --> A4(["400 MALFORMED_REQUEST<br/>or 415 UNSUPPORTED_MEDIA_TYPE"])
        A3 -- Yes --> B{"@Valid passes?"}
        B -- No --> B1(["400 Validation error<br/>ErrorValidationDTO with field errors"])
        B -- Yes --> C["userService.confirmChangeEmail(dto, userDetails.getId())"]
    end

    subgraph SVC["UserService.confirmChangeEmail (@Transactional, noRollbackFor InvalidCodeEmailChangeException)"]
        S1{"User found?<br/>findUserOrElseThrow"}
        S1 -- No --> E0
        S1 -- Yes --> S2{"Security state found?<br/>findByIdForUpdate (lock)"}
        S2 -- No --> E0
        S2 -- Yes --> S3{"Confirmation blocked?<br/>assertChangeEmailConfirmNotBlocked(now)<br/>5-min lockout after 5 wrong codes"}
        S3 -- Yes --> E6
        S3 -- No --> S4{"Has pending email change?"}
        S4 -- No --> E1["throw NoPendingEmailChangeException<br/>422 NO_PENDING_EMAIL_CHANGE"]
        S4 -- Yes --> S5{"Code expired?<br/>now is after expiresAt"}
        S5 -- Yes --> E2["throw ExpiredCodeException<br/>422 EXPIRED_CODE"]
        S5 -- No --> S6["Hash the provided code"]
        S6 --> S7{"Stored hash exists and matches?<br/>MessageDigest.isEqual (constant time)"}
        S7 -- No --> S8["registerChangeEmailConfirmFailure(now)<br/>persisted because of noRollbackFor<br/>the code is NOT invalidated on lockout"]
        S8 --> E3["throw InvalidCodeEmailChangeException<br/>422 INVALID_CODE"]
        S7 -- Yes --> S9{"Pending email already in use?<br/>existsByEmail"}
        S9 -- Yes --> E4["throw EmailAlreadyInUseException<br/>409 EMAIL_ALREADY_IN_USE"]
        S9 -- No --> S10["oldEmail = user.getEmail()"]
        S10 --> S11["user.changeEmail(pendingEmail)<br/>tokenVersion++ (all sessions invalidated)<br/>userRepository.flush()"]
        S11 --> S12{"DataIntegrityViolationException?"}
        S12 -- "Yes: users_email_key violated (race)" --> E4
        S12 -- "Yes: other constraint" --> E5["rethrow original exception<br/>500 INTERNAL_ERROR via generic handler"]
        S12 -- No --> S13["clearPendingEmailChange()"]
        S13 --> S14["Send security alert to the OLD email"]
        S14 --> S15["return MessageResponseDTO<br/>Email changed successfully."]
        E0["throw ResourceNotFoundException<br/>404 NOT_FOUND<br/>User or User Security State not found"]
        E6["throw ChangeEmailConfirmBlockedException(blockedUntil)<br/>429 CHANGE_EMAIL_CONFIRM_BLOCKED (ErrorResponseDTO)<br/>handled by BusinessException handler (no Retry-After header)"]
    end

    C --> S1
    S15 --> Z(["200 OK<br/>tokenVersion changed: previous tokens should stop working"])

    EM["SendEmailException<br/>500 SEND_EMAIL_ERROR<br/>whole transaction rolled back: email is NOT changed"]
    S14 -. mail failure .-> EM

    N1["NOTE: the alert email is sent before commit,<br/>so a send failure reverts a valid change"]
    N1 -.-> S14

    classDef err fill:#fdd,stroke:#c33,color:#600;
    classDef note fill:#e3f2fd,stroke:#1e88e5,color:#0d3c61;
    class A2,A4,B1,E0,E1,E2,E3,E4,E5,E6,EM err;
    class N1 note;
```

## 4. User Deactivation

```mermaid
flowchart TD
    subgraph CTRL["UserController"]
        A(["DELETE /api/users/me"]) --> A1{"Authenticated?<br/>JwtAuthFilter: type = ACCESS,<br/>status = ACTIVE and<br/>tokenVersion == User.tokenVersion"}
        A1 -- No --> A2(["401 UNAUTHORIZED via CustomAuthenticationEntryPoint<br/>ErrorResponseDTO (code: UNAUTHORIZED)"])
        A1 -- Yes --> C["userService.deactivateUser(userDetails.getId())"]
    end

    subgraph SVC["UserService.deactivateUser (@Transactional)"]
        S1{"User found?<br/>findByIdForUpdate (lock)"}
        S1 -- No --> E1["throw ResourceNotFoundException<br/>404 NOT_FOUND<br/>User not found."]
        S1 -- Yes --> S2["accountRepository.findByUserIdAndStatusForUpdate<br/>(userId, ACTIVE) (lock)"]
        S2 --> S3{"Any active account<br/>with balance != 0?"}
        S3 -- Yes --> E2["throw ActiveAccountWithBalanceException<br/>422 ACTIVE_ACCOUNTS_EXIST<br/>rollback, nothing changes"]
        S3 -- No --> S4["For each active account:<br/>account.closeAccount()<br/>status = CLOSED (only)"]
        S4 --> S5["user.deactivate()<br/>status = INACTIVE<br/>tokenVersion++ (invalidates sessions)"]
        S5 --> S6["Commit<br/>no notification email in these methods"]
    end

    C --> S1
    S6 --> Z(["204 No Content"])

    classDef err fill:#fdd,stroke:#c33,color:#600;
    class A2,E1,E2 err;
```

# Account

## 1. Account Creation

```mermaid
flowchart TD
    subgraph CTRL["AccountController"]
        A(["POST /api/accounts<br/>AccountRequestDTO<br/>accountType: CHECKING or SAVING"]) --> A1{"Authenticated?<br/>JwtAuthFilter: type = ACCESS,<br/>status = ACTIVE and<br/>tokenVersion == User.tokenVersion"}
        A1 -- No --> A2(["401 UNAUTHORIZED via CustomAuthenticationEntryPoint<br/>ErrorResponseDTO (code: UNAUTHORIZED)"])
        A1 -- Yes --> A3{"Body readable and<br/>Content-Type supported?"}
        A3 -- "No: invalid AccountType enum" --> A4(["400 Validation error<br/>ErrorValidationDTO with accepted values"])
        A3 -- "No: malformed JSON or media type" --> A5(["400 MALFORMED_REQUEST<br/>or 415 UNSUPPORTED_MEDIA_TYPE"])
        A3 -- Yes --> B{"@Valid passes?<br/>accountType != null"}
        B -- No --> B1(["400 Validation error<br/>ErrorValidationDTO with field errors"])
        B -- Yes --> C["accountRegistrationService.create(dto, userDetails.getId())"]
    end

    subgraph REG["AccountRegistrationService (no transaction)"]
        D["try: accountService.createAccount(dto, userId)"]
        X{"catch DataIntegrityViolationException<br/>constraint == uk_account_user_type_active?"}
        X -- Yes --> E2["throw AccountTypeAlreadyExistException<br/>409 ACCOUNT_TYPE_ALREADY_EXISTS"]
        X -- No --> E3["rethrow original exception<br/>500 INTERNAL_ERROR via generic handler"]
    end

    subgraph SVC["AccountService.createAccount (@Transactional)"]
        S1{"User found?<br/>userRepository.findById"}
        S1 -- No --> E1["throw ResourceNotFoundException<br/>404 NOT_FOUND<br/>User not found."]
        S1 -- Yes --> S2{"Active/non-closed account<br/>of same type exists?<br/>existsByUserIdAndAccountTypeAndStatusNot"}
        S2 -- Yes --> E2S["throw AccountTypeAlreadyExistException<br/>409 ACCOUNT_TYPE_ALREADY_EXISTS"]
        S2 -- No --> S3["generateAccountNumber()<br/>9-digit random, loops while existsByAccountNumber"]
        S3 --> S4["new Account(user, accountNumber, accountType)<br/>balance = 0, status = ACTIVE"]
        S4 --> S5["accountRepository.save(account)"]
        S5 --> S6["accountSecurityStateRepository.save<br/>(new AccountSecurityState(saved))"]
        S6 --> S7["return AccountResponseDTO.from(saved)"]
    end

    C --> D
    D --> S1
    S5 -. unique index violation, rollback .-> X
    S7 --> Z(["201 Created<br/>AccountResponseDTO"])

    classDef err fill:#fdd,stroke:#c33,color:#600;
    class A2,A4,A5,B1,E1,E2,E2S,E3 err;
```

## 2a. Account Closure (request)

```mermaid
flowchart TD
    subgraph CTRL["AccountController"]
        A(["POST /api/accounts/{accountId}/closure-request"]) --> A1{"Authenticated?<br/>JwtAuthFilter: type = ACCESS,<br/>status = ACTIVE and<br/>tokenVersion == User.tokenVersion"}
        A1 -- No --> A2(["401 UNAUTHORIZED via CustomAuthenticationEntryPoint<br/>ErrorResponseDTO (code: UNAUTHORIZED)"])
        A1 -- Yes --> A3{"accountId is a valid UUID?"}
        A3 -- No --> A4(["400 INVALID_PARAMETER"])
        A3 -- Yes --> C["accountService.closeAccountRequest(accountId, userDetails.getId())"]
    end

    subgraph SVC["AccountService.closeAccountRequest (@Transactional)"]
        S1{"Account found for user?<br/>findByIdAndUserIdForUpdate (lock)"}
        S1 -- No --> E0["throw ResourceNotFoundException<br/>404 NOT_FOUND<br/>Account not found."]
        S1 -- Yes --> S2{"AccountSecurityState found?<br/>findById(accountId)"}
        S2 -- No --> E1["throw ResourceNotFoundException<br/>404 NOT_FOUND<br/>Account token not found."]
        S2 -- Yes --> S3{"Request blocked?<br/>assertClosureRequestNotBlock(now)<br/>2-min cooldown after a request"}
        S3 -- Yes --> E2["throw ClosureAccountBlockedException(blockedUntil)<br/>429 CLOSURE_ACCOUNT_BLOCKED (ErrorResponseDTO)<br/>handled by BusinessException handler (no Retry-After header)"]
        S3 -- No --> S4{"Status is CLOSED?"}
        S4 -- Yes --> E3["throw AccountAlreadyClosedException<br/>409 ACCOUNT_ALREADY_CLOSED"]
        S4 -- No --> S5{"Balance != 0?"}
        S5 -- Yes --> E4["throw AccountHasBalanceException<br/>422 ACCOUNT_HAS_BALANCE"]
        S5 -- No --> S6["Generate 6-digit code<br/>HashUtils.generateTokenHash(code)"]
        S6 --> S7["state.startClosureRequest(codeHash, now)<br/>code TTL 5 min, resets confirm attempts"]
        S7 --> S8["state.closureRequestCooldown(now)<br/>starts 2-min request cooldown"]
        S8 --> S9["Send closure code email<br/>to account.getUser().getEmail()"]
        S9 --> S10["return MessageResponseDTO<br/>A confirmation email has been sent. The code expires in 5 minutes."]
    end

    C --> S1
    S10 --> Z(["202 Accepted<br/>account remains ACTIVE"])

    EM["SendEmailException<br/>500 SEND_EMAIL_ERROR<br/>transaction rolled back: code and cooldown are NOT saved"]
    S9 -. mail failure .-> EM

    N1["NOTE: email is sent synchronously inside the transaction,<br/>while the account row is locked (FOR UPDATE)"]
    N1 -.-> S9

    classDef err fill:#fdd,stroke:#c33,color:#600;
    classDef note fill:#e3f2fd,stroke:#1e88e5,color:#0d3c61;
    class A2,A4,E0,E1,E2,E3,E4,EM err;
    class N1 note;
```

## 2b. Account Closure (confirmation)

```mermaid
flowchart TD
    subgraph CTRL["AccountController"]
        A(["POST /api/accounts/{accountId}/closure-confirmation<br/>CodeRequestDTO (code = 6 digits)"]) --> A1{"Authenticated?<br/>JwtAuthFilter: type = ACCESS,<br/>status = ACTIVE and<br/>tokenVersion == User.tokenVersion"}
        A1 -- No --> A2(["401 UNAUTHORIZED via CustomAuthenticationEntryPoint<br/>ErrorResponseDTO (code: UNAUTHORIZED)"])
        A1 -- Yes --> A3{"accountId is a valid UUID?"}
        A3 -- No --> A4(["400 INVALID_PARAMETER"])
        A3 -- Yes --> A5{"Body readable and<br/>Content-Type supported?"}
        A5 -- No --> A6(["400 MALFORMED_REQUEST<br/>or 415 UNSUPPORTED_MEDIA_TYPE"])
        A5 -- Yes --> B{"@Valid passes?"}
        B -- No --> B1(["400 Validation error<br/>ErrorValidationDTO with field errors"])
        B -- Yes --> C["accountService.closeAccountConfirm(dto, accountId, userDetails.getId())"]
    end

    subgraph SVC["AccountService.closeAccountConfirm (@Transactional, noRollbackFor InvalidClosureCodeException & ExpiredClosureCodeException)"]
        S1{"Account found for user?<br/>findByIdAndUserIdForUpdate (lock)"}
        S1 -- No --> E0["throw ResourceNotFoundException<br/>404 NOT_FOUND<br/>Account not found."]
        S1 -- Yes --> S2{"AccountSecurityState found?<br/>findById(accountId)"}
        S2 -- No --> E1["throw ResourceNotFoundException<br/>404 NOT_FOUND<br/>Account token not found."]
        S2 -- Yes --> S3{"Confirmation blocked?<br/>assertClosureConfirmNotBlock(now)<br/>3-min lockout after 5 wrong codes"}
        S3 -- Yes --> E2["throw ClosureAccountBlockedException(blockedUntil)<br/>429 CLOSURE_ACCOUNT_BLOCKED (ErrorResponseDTO)<br/>handled by BusinessException handler (no Retry-After header)"]
        S3 -- No --> S4{"Status is CLOSED?"}
        S4 -- Yes --> E3["throw AccountAlreadyClosedException<br/>409 ACCOUNT_ALREADY_CLOSED"]
        S4 -- No --> S5{"Balance != 0?"}
        S5 -- Yes --> E4["throw AccountHasBalanceException<br/>422 ACCOUNT_HAS_BALANCE"]
        S5 -- No --> S6{"Has pending closure request?<br/>closureCodeHash != null and<br/>closureCodeExpiresAt != null"}
        S6 -- No --> E5["throw NoPendingClosureException<br/>409 NO_PENDING_CLOSURE_REQUEST"]
        S6 -- Yes --> S7{"Code expired?<br/>closureCodeExpiresAt.isBefore(now)"}
        S7 -- Yes --> S8["state.clearClosureCode()<br/>persisted because of noRollbackFor"]
        S8 --> E6["throw ExpiredClosureCodeException<br/>422 CLOSURE_TOKEN_EXPIRED"]
        S7 -- No --> S9["Hash provided code<br/>HashUtils.generateTokenHash(code)"]
        S9 --> S10{"Hash matches stored hash?<br/>MessageDigest.isEqual (constant time)"}
        S10 -- No --> S11["state.registerClosureConfirmFailure(now)<br/>persisted because of noRollbackFor<br/>5th failure: 3-min lockout (code is NOT cleared)"]
        S11 --> E7["throw InvalidClosureCodeException<br/>422 INVALID_CLOSURE_TOKEN"]
        S10 -- Yes --> S12["account.closeAccount()<br/>status = CLOSED"]
        S12 --> S13["state.resetClosureRequest()<br/>clears code and resets request/confirm limiters"]
        S13 --> S14["accountRepository.saveAndFlush(account)<br/>populates updatedAt for response"]
        S14 --> S15["return ClosureAccountResponseDTO<br/>(id, accountNumber, status, updatedAt)"]
    end

    C --> S1
    S15 --> Z(["200 OK<br/>ClosureAccountResponseDTO"])

    classDef err fill:#fdd,stroke:#c33,color:#600;
    class A2,A4,A6,B1,E0,E1,E2,E3,E4,E5,E6,E7 err;
```

# Transaction

## 1. Deposit

```mermaid
flowchart TD
    subgraph CTRL["TransactionController"]
        A(["POST /api/transactions/deposit<br/>DepositRequestDTO<br/>(toAccountId, amount >= 0.01, description)"]) --> A1{"Authenticated?<br/>JwtAuthFilter: type = ACCESS,<br/>status = ACTIVE and<br/>tokenVersion == User.tokenVersion"}
        A1 -- No --> A2(["401 UNAUTHORIZED via CustomAuthenticationEntryPoint<br/>ErrorResponseDTO (code: UNAUTHORIZED)"])
        A1 -- Yes --> A3{"Body readable and<br/>Content-Type supported?"}
        A3 -- No --> A4(["400 MALFORMED_REQUEST<br/>or 415 UNSUPPORTED_MEDIA_TYPE"])
        A3 -- Yes --> B{"@Valid passes?"}
        B -- No --> B1(["400 Validation error<br/>ErrorValidationDTO with field errors"])
        B -- Yes --> C["transactionService.depositFund(dto)"]
    end

    subgraph SVC["TransactionService.depositFund (@Transactional)"]
        S1{"Destination account found?<br/>findByIdForUpdate (lock)<br/>no userId ownership check"}
        S1 -- No --> E1["throw ResourceNotFoundException<br/>404 NOT_FOUND<br/>Account not found."]
        S1 -- Yes --> S2{"Status is ACTIVE?"}
        S2 -- No --> E2["throw AccountNotActiveException<br/>422 ACCOUNT_NOT_ACTIVE"]
        S2 -- Yes --> S3["destinationAccount.deposit(amount)<br/>balance += amount"]
        S3 --> S4["accountRepository.save(destinationAccount)"]
        S4 --> S5["new Transaction(null, toAccountId, amount,<br/>BRL, DEPOSIT, COMPLETED, description)"]
        S5 --> S6["transactionRepository.save(transaction)"]
        S6 --> S7["return TransactionResponseDTO.from(transaction)"]
    end

    C --> S1
    S7 --> Z(["201 Created<br/>TransactionResponseDTO"])

    N1["NOTE: endpoint requires JWT authentication,<br/>but does not verify ownership of toAccountId<br/>(supports external deposits to any active account)"]
    N1 -.-> S1

    classDef err fill:#fdd,stroke:#c33,color:#600;
    classDef note fill:#e3f2fd,stroke:#1e88e5,color:#0d3c61;
    class A2,A4,B1,E1,E2 err;
    class N1 note;
```

## 2. Withdrawal

```mermaid
flowchart TD
    subgraph CTRL["TransactionController"]
        A(["POST /api/transactions/withdraw<br/>WithdrawRequestDTO<br/>(fromAccountId, amount >= 0.01, description)"]) --> A1{"Authenticated?<br/>JwtAuthFilter: type = ACCESS,<br/>status = ACTIVE and<br/>tokenVersion == User.tokenVersion"}
        A1 -- No --> A2(["401 UNAUTHORIZED via CustomAuthenticationEntryPoint<br/>ErrorResponseDTO (code: UNAUTHORIZED)"])
        A1 -- Yes --> A3{"Body readable and<br/>Content-Type supported?"}
        A3 -- No --> A4(["400 MALFORMED_REQUEST<br/>or 415 UNSUPPORTED_MEDIA_TYPE"])
        A3 -- Yes --> B{"@Valid passes?"}
        B -- No --> B1(["400 Validation error<br/>ErrorValidationDTO with field errors"])
        B -- Yes --> C["transactionService.withdrawFund(dto, userDetails.getId())"]
    end

    subgraph SVC["TransactionService.withdrawFund (@Transactional)"]
        S1{"Source account found for user?<br/>findByIdAndUserIdForUpdate (lock)"}
        S1 -- No --> E1["throw ResourceNotFoundException<br/>404 NOT_FOUND<br/>Account not found."]
        S1 -- Yes --> S2{"Status is ACTIVE?"}
        S2 -- No --> E2["throw AccountNotActiveException<br/>422 ACCOUNT_NOT_ACTIVE"]
        S2 -- Yes --> S3["new Transaction(fromAccountId, null, amount,<br/>BRL, WITHDRAWAL, COMPLETED, description)"]
        S3 --> S4{"account.withdraw(amount)<br/>balance >= amount?"}
        S4 -- No --> E3["throw InsufficientBalanceException<br/>422 INSUFFICIENT_BALANCE<br/>rollback, nothing saved"]
        S4 -- Yes --> S5["balance -= amount"]
        S5 --> S6["transactionRepository.save(transaction)"]
        S6 --> S7["return TransactionResponseDTO.from(transaction)"]
    end

    C --> S1
    S7 --> Z(["201 Created<br/>TransactionResponseDTO"])

    classDef err fill:#fdd,stroke:#c33,color:#600;
    class A2,A4,B1,E1,E2,E3 err;
```

## 3. Transfer

```mermaid
flowchart TD
    subgraph CTRL["TransactionController"]
        A(["POST /api/transactions/transfer/{accountId}<br/>TransferFundRequestDTO<br/>(toAccountNumber, amount >= 0.01, description)"]) --> A1{"Authenticated?<br/>JwtAuthFilter: type = ACCESS,<br/>status = ACTIVE and<br/>tokenVersion == User.tokenVersion"}
        A1 -- No --> A2(["401 UNAUTHORIZED via CustomAuthenticationEntryPoint<br/>ErrorResponseDTO (code: UNAUTHORIZED)"])
        A1 -- Yes --> A3{"accountId is a valid UUID?"}
        A3 -- No --> A4(["400 INVALID_PARAMETER"])
        A3 -- Yes --> A5{"Body readable and<br/>Content-Type supported?"}
        A5 -- No --> A6(["400 MALFORMED_REQUEST<br/>or 415 UNSUPPORTED_MEDIA_TYPE"])
        A5 -- Yes --> B{"@Valid passes?"}
        B -- No --> B1(["400 Validation error<br/>ErrorValidationDTO with field errors"])
        B -- Yes --> C["transactionService.transferFund(accountId, dto, userDetails.getId())"]
    end

    subgraph SVC["TransactionService.transferFund (@Transactional)"]
        S1{"Source account found for user?<br/>findIdByIdAndUserId"}
        S1 -- No --> E1["throw ResourceNotFoundException<br/>404 NOT_FOUND<br/>Account not found."]
        S1 -- Yes --> S2{"Destination account found?<br/>findIdByAccountNumber(toAccountNumber)"}
        S2 -- No --> E2["throw ResourceNotFoundException<br/>404 NOT_FOUND<br/>Destination account unavailable."]
        S2 -- Yes --> S3{"sourceId == destinationId?"}
        S3 -- Yes --> E3["throw SameAccountTransferException<br/>422 SAME_ACCOUNT_TRANSFER"]
        S3 -- No --> S4["findAllByIdForUpdate([sourceId, destinationId])<br/>pessimistic lock ordered by a.id (deadlock-safe)"]
        S4 --> S5{"Both accounts loaded?"}
        S5 -- No --> E1
        S5 -- Yes --> S6{"Both source and destination<br/>have status == ACTIVE?"}
        S6 -- No --> E2
        S6 -- Yes --> S7{"source.withdraw(amount)<br/>balance >= amount?"}
        S7 -- No --> E4["throw InsufficientBalanceException<br/>422 INSUFFICIENT_BALANCE<br/>rollback, nothing changes"]
        S7 -- Yes --> S8["destination.deposit(amount)<br/>source -= amount, destination += amount"]
        S8 --> S9["new Transaction(sourceId, destinationId, amount,<br/>BRL, TRANSFER, COMPLETED, description)"]
        S9 --> S10["transactionRepository.save(transaction)"]
        S10 --> S11["return TransactionResponseDTO.from(transaction)"]
    end

    C --> S1
    S11 --> Z(["201 Created<br/>TransactionResponseDTO"])

    classDef err fill:#fdd,stroke:#c33,color:#600;
    class A2,A4,A6,B1,E1,E2,E3,E4 err;
```

# Auth

## 1. Login

```mermaid
flowchart TD
    subgraph CTRL["AuthController"]
        A(["POST /api/auth/login (public, permitAll)<br/>LoginRequestDTO (cpf = 11 digits, password)"]) --> A1{"Body readable and<br/>Content-Type supported?"}
        A1 -- No --> A2(["400 MALFORMED_REQUEST<br/>or 415 UNSUPPORTED_MEDIA_TYPE"])
        A1 -- Yes --> B{"@Valid passes?"}
        B -- No --> B1(["400 Validation error<br/>ErrorValidationDTO with field errors"])
        B -- Yes --> C["authService.login(dto)"]
    end

    subgraph SVC["AuthService.login (@Transactional, noRollbackFor InvalidCredentialsException & UserLockedException)"]
        S1{"User found by CPF?<br/>userRepository.findByCpf"}
        S1 -- No --> E1["throw InvalidCredentialsException<br/>401 INVALID_CREDENTIALS<br/>prevents CPF enumeration"]
        S1 -- Yes --> S2["Fetch UserSecurityState<br/>or create and save a new one"]
        S2 --> S3{"Currently locked?<br/>securityState.isLocked(now)"}
        S3 -- Yes --> E2["throw UserLockedException(remainingSeconds, remainingMinutes)<br/>429 USER_LOCKED + Retry-After header"]
        S3 -- No --> S4{"Expired lock?<br/>hasExpiredLock(now)"}
        S4 -- Yes --> S5["securityState.resetFailedAttempts()<br/>auto-unlock"]
        S4 -- No --> S6
        S5 --> S6{"passwordMatches and<br/>user.status == ACTIVE?"}
        S6 -- No --> S7["securityState.incrementFailedAttempts()"]
        S7 --> S8{"failedLoginAttempts >= 5?"}
        S8 -- Yes --> S9["lockUntil(now + 15 min)<br/>securityStateRepository.save (noRollbackFor)"]
        S9 --> E3["throw UserLockedException(900s, 15m)<br/>429 USER_LOCKED + Retry-After: 900"]
        S8 -- No --> S10["securityStateRepository.save (noRollbackFor)"]
        S10 --> E1
        S6 -- Yes --> S11["If failedLoginAttempts > 0:<br/>resetFailedAttempts() and save"]
        S11 --> S12["jwtService.generateAccessToken(userId, tokenVersion)<br/>jwtService.generateRefreshToken(userId, tokenVersion)"]
        S12 --> S13["return LoginResponseDTO<br/>(accessToken, refreshToken, userId, expiresIn, refreshExpiresIn)"]
    end

    C --> S1
    S13 --> Z(["200 OK<br/>LoginResponseDTO"])

    classDef err fill:#fdd,stroke:#c33,color:#600;
    class A2,B1,E1,E2,E3 err;
```

## 2. Refresh Token

```mermaid
flowchart TD
    subgraph CTRL["AuthController"]
        A(["POST /api/auth/refresh (public, permitAll)<br/>RefreshRequestDTO (refreshToken)"]) --> A1{"Body readable and<br/>Content-Type supported?"}
        A1 -- No --> A2(["400 MALFORMED_REQUEST<br/>or 415 UNSUPPORTED_MEDIA_TYPE"])
        A1 -- Yes --> B{"@Valid passes?"}
        B -- No --> B1(["400 Validation error<br/>ErrorValidationDTO with field errors"])
        B -- Yes --> C["authService.refreshToken(dto)"]
    end

    subgraph SVC["AuthService.refreshToken (@Transactional, readOnly = true)"]
        S1{"JWT signature/exp valid and<br/>claim type == REFRESH?"}
        S1 -- No --> E1["throw InvalidRefreshTokenException<br/>401 INVALID_REFRESH_TOKEN"]
        S1 -- Yes --> S2{"Subject is a valid UUID?<br/>parseUserId(jwt)"}
        S2 -- No --> E1
        S2 -- Yes --> S3{"User found by ID?<br/>userRepository.findById"}
        S3 -- No --> E1
        S3 -- Yes --> S4{"User status == ACTIVE?"}
        S4 -- No --> E1
        S4 -- Yes --> S5{"User.tokenVersion ==<br/>JWT tokenVersion?"}
        S5 -- No --> E1
        S5 -- Yes --> S6["Generate new accessToken and refreshToken<br/>with current tokenVersion"]
        S6 --> S7["return RefreshResponseDTO<br/>(accessToken, refreshToken, userId, expiresIn, refreshExpiresIn)"]
    end

    C --> S1
    S7 --> Z(["200 OK<br/>RefreshResponseDTO"])

    N1["NOTE: refresh tokens are stateless JWTs;<br/>incrementing User.tokenVersion revokes all active sessions"]
    N1 -.-> S5

    classDef err fill:#fdd,stroke:#c33,color:#600;
    classDef note fill:#e3f2fd,stroke:#1e88e5,color:#0d3c61;
    class A2,B1,E1 err;
    class N1 note;
```

## 3. Logout

```mermaid
flowchart TD
    subgraph CTRL["AuthController"]
        A(["POST /api/auth/logout"]) --> A1{"Authenticated?<br/>JwtAuthFilter: type = ACCESS,<br/>status = ACTIVE and<br/>tokenVersion == User.tokenVersion"}
        A1 -- No --> A2(["401 UNAUTHORIZED via CustomAuthenticationEntryPoint<br/>ErrorResponseDTO (code: UNAUTHORIZED)"])
        A1 -- Yes --> C["authService.logout(userDetails.getId())"]
    end

    subgraph SVC["AuthService.logout (@Transactional)"]
        S1{"User found?<br/>userRepository.findById"}
        S1 -- No --> E1["throw InvalidAccessTokenException<br/>401 INVALID_ACCESS_TOKEN"]
        S1 -- Yes --> S2["user.invalidateSessions()<br/>tokenVersion++ (invalidates all access & refresh tokens)"]
    end

    C --> S1
    S2 --> Z(["204 No Content"])

    classDef err fill:#fdd,stroke:#c33,color:#600;
    class A2,E1 err;
```