package io.gitlab.pedroaugusto000.bankingsystem.auth.dto;

import io.gitlab.pedroaugusto000.bankingsystem.auth.validation.ValidPassword;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record LoginRequestDTO(
        @NotBlank(message = "CPF is required.")
        @Pattern(regexp = "\\d{11}", message = "CPF must contain exactly 11 digits")
        String cpf,

        @NotBlank(message = "Password is required.")
        @ValidPassword
        String password
) {}
