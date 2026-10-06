package io.gitlab.pedroaugusto000.bankingsystem.account.dto;

import io.gitlab.pedroaugusto000.bankingsystem.account.model.Account;
import io.gitlab.pedroaugusto000.bankingsystem.account.model.enums.AccountStatus;
import io.gitlab.pedroaugusto000.bankingsystem.account.model.enums.AccountType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AccountResponseDTO (
        UUID id,
        UUID userId,
        String accountNumber,
        AccountType accountType,
        BigDecimal balance,
        AccountStatus status,
        Instant createdAt
) {
    public static AccountResponseDTO from(Account account) {
        return new AccountResponseDTO(
                account.getId(),
                account.getUser().getId(),
                account.getAccountNumber(),
                account.getAccountType(),
                account.getBalance(),
                account.getStatus(),
                account.getCreatedAt()
        );
    }
}
