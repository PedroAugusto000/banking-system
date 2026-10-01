package io.gitlab.pedroaugusto000.bankingsystem.application.dto;

import java.time.Instant;

public record ErrorResponseDTO(
        String title,
        int status,
        String detail,
        String instance,
        Instant timestamp,
        String code
) {}
