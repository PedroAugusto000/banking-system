# Roadmap

## v.0.1 - Release

### Fixes


### Features
- [ ] Resend closure account code (invalidating the previous code when a new one is generated) ;

### Tests
- [ ] AuthService
- [ ] AccountService
- [ ] TransactionService
- [ ] AuthController
- [ ] AccountController
- [ ] TransactionController
- [ ] Entities: Account, AccountSecurityState, Transaction
- [ ] Security Unit Tests

---

## Mapped for v.0.2 - Release
- Password recovery (forgot/reset).
- Idempotency key for deposit, withdrawal, transfer.
- Session per device.
- Rate limiting per IP.
- Auditing for security and financial.
- Roles USER/ADMIN with block/unblocked account.
- Better statement: credit/debit, balanceAfter, filter per type, max size, pageable with custom DTO.
- API Version Control (/api/v1/***).
- User account reactivation.
- PostgreSQL Testcontainers.
- Pipeline.
- OpenAPI.
- Actuator, structure logs, correlation ID.

## Next versions
- LGPD.
- PIX (Keys, QR Code), TED/DOC and boleto (payment slip).
- Savings Account Interest.
- Credit Analysis, loans, bank cards, overdraft.
- Schedule transfers.
- Reversal with Approval Workflow.
- Statement export (PDF/CSV).