package io.gitlab.pedroaugusto000.bankingsystem.transaction.dto;

import io.gitlab.pedroaugusto000.bankingsystem.transaction.model.Transaction;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.model.enums.TransactionStatus;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.model.enums.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransactionResponseDTO(
        UUID id,
        UUID fromAccountId,
        UUID toAccountId,
        BigDecimal amount,
        String currency,
        TransactionType type,
        TransactionStatus status,
        String description,
        Instant createdAt
) {

    public static TransactionResponseDTO from(Transaction transaction) {
        return new TransactionResponseDTO(
                transaction.getId(),
                transaction.getFromAccountId(),
                transaction.getToAccountId(),
                transaction.getAmount(),
                transaction.getCurrency(),
                transaction.getType(),
                transaction.getStatus(),
                transaction.getDescription(),
                transaction.getCreatedAt()
        );
    }
}
