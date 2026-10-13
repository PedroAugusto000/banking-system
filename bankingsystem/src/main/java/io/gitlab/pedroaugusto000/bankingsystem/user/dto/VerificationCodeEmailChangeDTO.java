package io.gitlab.pedroaugusto000.bankingsystem.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VerificationCodeEmailChangeDTO(
        @NotBlank(message = "Current password is required.")
        String currentPassword,

        @NotBlank(message = "Code is required.")
        @Size(max = 6, message = "Maximum of 6 characters")
        String code
) {}
