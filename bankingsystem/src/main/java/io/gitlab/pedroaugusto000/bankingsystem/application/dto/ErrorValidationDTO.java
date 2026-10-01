package io.gitlab.pedroaugusto000.bankingsystem.application.dto;

import java.time.Instant;
import java.util.List;

public record ErrorValidationDTO (
        String title,
        int status,
        String detail,
        String instance,
        Instant timestmap,
        List<FieldErrorDTO> errors
) {}
