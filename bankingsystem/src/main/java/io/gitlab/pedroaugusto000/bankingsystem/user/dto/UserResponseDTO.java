package io.gitlab.pedroaugusto000.bankingsystem.user.dto;

import io.gitlab.pedroaugusto000.bankingsystem.user.model.User;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.enums.Status;

import java.time.Instant;
import java.util.UUID;

public record UserResponseDTO (
        UUID id,
        String cpf,
        String name,
        String email,
        Status status,
        Instant createdAt
) {
    // User -> UserResponseDTO
    public static UserResponseDTO from(User user) {
        return new UserResponseDTO(
                user.getId(),
                user.getCpf(),
                user.getName(),
                user.getEmail(),
                user.getStatus(),
                user.getCreatedAt()
        );
    }
}
