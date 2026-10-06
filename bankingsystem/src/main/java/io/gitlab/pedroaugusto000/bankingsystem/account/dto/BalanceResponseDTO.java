package io.gitlab.pedroaugusto000.bankingsystem.account.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record BalanceResponseDTO(
        UUID accountId,
        String accountNumber,
        BigDecimal balance,
        String currency
) {}
