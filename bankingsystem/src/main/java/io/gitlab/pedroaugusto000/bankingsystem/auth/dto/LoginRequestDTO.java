package io.gitlab.pedroaugusto000.bankingsystem.auth.dto;

public record LoginRequestDTO(
        String cpf,
        String password
) {}
