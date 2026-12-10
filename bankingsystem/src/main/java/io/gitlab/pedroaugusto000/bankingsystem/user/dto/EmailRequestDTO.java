package io.gitlab.pedroaugusto000.bankingsystem.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record EmailRequestDTO(
        @Email
        @NotBlank(message = "Email is required.")
        String email
) {}
