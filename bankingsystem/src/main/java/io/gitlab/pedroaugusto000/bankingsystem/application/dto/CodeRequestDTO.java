package io.gitlab.pedroaugusto000.bankingsystem.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CodeRequestDTO (
        @NotBlank(message = "Code is required.")
        @Pattern(regexp = "\\d{6}", message = "Code must have 6 digits.")
        String code
) {}
