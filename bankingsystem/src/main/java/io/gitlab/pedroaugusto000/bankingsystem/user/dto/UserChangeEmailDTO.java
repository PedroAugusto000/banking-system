package io.gitlab.pedroaugusto000.bankingsystem.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserChangeEmailDTO(
        @NotBlank(message = "Current password is required.")
        String currentPassword,

        @NotBlank(message = "New email is required.")
        @Email(message = "Email must be valid.")
        @Size(max = 100, message = "The email must be no longer than 100 characters")
        String newEmail
) {
        public UserChangeEmailDTO {
                if(newEmail != null) {
                        newEmail = newEmail.toLowerCase();
                }
        }
}
