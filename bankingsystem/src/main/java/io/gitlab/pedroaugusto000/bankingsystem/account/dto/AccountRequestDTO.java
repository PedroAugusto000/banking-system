package io.gitlab.pedroaugusto000.bankingsystem.account.dto;

import io.gitlab.pedroaugusto000.bankingsystem.account.model.enums.AccountType;
import jakarta.validation.constraints.NotNull;

public record AccountRequestDTO(
        @NotNull(message = "Account type is required.")
        AccountType accountType
) {}
