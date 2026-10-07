package io.gitlab.pedroaugusto000.bankingsystem.account.dto;

import io.gitlab.pedroaugusto000.bankingsystem.account.model.enums.AccountStatus;

import java.time.Instant;
import java.util.UUID;

public record ClosureAccountResponseDTO(

        UUID id,
        String accountNumber,
        AccountStatus status,
        Instant updatedAt

) {}
