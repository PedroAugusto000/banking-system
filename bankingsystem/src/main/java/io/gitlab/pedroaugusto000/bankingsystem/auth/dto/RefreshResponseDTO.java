package io.gitlab.pedroaugusto000.bankingsystem.auth.dto;

import java.util.UUID;

public record RefreshResponseDTO (
        String accessToken,
        UUID userId,
        long expiresIn
){}
