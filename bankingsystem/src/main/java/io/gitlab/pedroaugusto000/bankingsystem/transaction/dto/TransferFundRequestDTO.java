package io.gitlab.pedroaugusto000.bankingsystem.transaction.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

public record TransferFundRequestDTO(

        @NotBlank(message = "Account number is required.")
        String toAccountNumber,

        @NotNull(message = "Amount is required.")
        @DecimalMin(value = "0.01", message = "Amount must be at least 0.01.")
        BigDecimal amount,

        @Size(message = "Description must not exceed 255 characters", max = 255)
        String description
) {
        public TransferFundRequestDTO {
                if (amount != null && amount.scale() <= 2) {
                        amount = amount.setScale(2, RoundingMode.UNNECESSARY);
                }
        }
}
