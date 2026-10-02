package io.gitlab.pedroaugusto000.bankingsystem.user.dto;

import io.gitlab.pedroaugusto000.bankingsystem.auth.validation.ValidPassword;
import jakarta.validation.constraints.NotBlank;

public record UserChangePasswordDTO(
        @NotBlank(message = "Current password is required.")
        String currentPassword,

        @NotBlank(message = "New password is required.")
        @ValidPassword
        String newPassword
) {}
