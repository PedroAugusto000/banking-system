package io.gitlab.pedroaugusto000.bankingsystem.application.dto;

import jakarta.validation.constraints.NotBlank;

public record CodeRequestDTO (
        @NotBlank(message = "Code is required.")
        String code
) {}
