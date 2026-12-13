package io.gitlab.pedroaugusto000.bankingsystem.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.Locale;

public record UserActivateAccountDTO(
        @NotBlank(message = "Email is required.")
        @Email(message = "Email must be a valid email format.")
        String email,

        @NotBlank(message = "Code is required.")
        @Pattern(regexp = "\\d{6}", message = "Code must contain exacly 6 numeric digits.")
        String code
) {
        public UserActivateAccountDTO {
                if(email != null) {
                        email = email.toLowerCase(Locale.ROOT);
                }
        }
}
