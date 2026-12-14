package io.gitlab.pedroaugusto000.bankingsystem.user.dto;

import io.gitlab.pedroaugusto000.bankingsystem.auth.validation.ValidPassword;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.br.CPF;

import java.util.Locale;

public record UserRequestDTO (
        @NotBlank(message = "CPF is required.")
        @Pattern(regexp = "\\d{11}", message = "CPF must contain exactly 11 digits.")
        @CPF(message = "CPF is not valid.")
        String cpf,

        @NotBlank(message = "Name is required.")
        @Size(min = 3, max = 100, message = "Name length must be between 3 and 100 characters.")
        String name,

        @NotBlank(message = "Email is required.")
        @Email(message = "Email must be a valid email format.")
        String email,

        @NotBlank(message = "Password is required.")
        @ValidPassword
        String password
){
        public UserRequestDTO {
                if(email != null) {
                        email = email.toLowerCase(Locale.ROOT);
                }
        }
}
