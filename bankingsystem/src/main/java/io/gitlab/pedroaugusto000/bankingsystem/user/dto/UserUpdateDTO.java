package io.gitlab.pedroaugusto000.bankingsystem.user.dto;

import jakarta.validation.constraints.Size;

public record UserUpdateDTO(
        @Size(min = 3, max = 100, message = "Name length must be between 3 and 100 characters.")
        String name
) {}
