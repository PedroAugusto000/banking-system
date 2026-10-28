package io.gitlab.pedroaugusto000.bankingsystem.user.service;

import io.gitlab.pedroaugusto000.bankingsystem.application.dto.MessageResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.application.util.HashUtils;
import io.gitlab.pedroaugusto000.bankingsystem.user.dto.UserChangeEmailDTO;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.User;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.UserSecurityState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("UserService.changeEmail")
public class UserServiceChangeEmailRequestTest extends UserServiceTestBase{

    private static final String NEW_EMAIL = "new_email@email.com";

    private static final String EXPECTED_MESSAGE = "A code is sent to your email to confirm email change. The current email is only replaced after the code is confirmed.";

    @Nested
    @DisplayName("when request is valid")
    class WhenRequestIsValid {

        @Captor private ArgumentCaptor<String> codeCaptor;

        private UUID userId;
        private UserSecurityState userState;
        private User user;

        @BeforeEach
        void setUp() {
            userId = UUID.randomUUID();
            user = newUser();
            userState = newUserState(user);

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(securityStateRepository.findById(user.getId())).thenReturn(Optional.of(userState));
            when(passwordEncoder.matches(RAW_PASSWORD, ENCODED_PASSWORD)).thenReturn(true);
        }

        @Test
        @DisplayName("Should start email change and send a 6-digit code to the new email")
        void shouldStartEmailChangeAndSendCodeToNewEmail() {
            // Act
            userService.changeEmail(new UserChangeEmailDTO(RAW_PASSWORD, NEW_EMAIL), userId);

            // Assert
            verify(notificationService).sendCodeEmailChange(eq(NEW_EMAIL), codeCaptor.capture());

            String code = codeCaptor.getValue();
            assertThat(code).matches("\\d{6}");
        }

        @Test
        @DisplayName("Should store pending email and verification code hash in security state when request is valid")
        void shouldStorePendingEmailAndCodeHash_whenRequestIsValid() {
            // Act
            userService.changeEmail(new UserChangeEmailDTO(RAW_PASSWORD, NEW_EMAIL), userId);

            // Assert
            verify(notificationService).sendCodeEmailChange(eq(NEW_EMAIL), codeCaptor.capture());
            String code = codeCaptor.getValue();

            // expected / actual
            assertEquals(NEW_EMAIL, userState.getPendingEmailChange());
            assertEquals(HashUtils.generateTokenHash(code), userState.getChangeEmailVerificationCodeHash());
        }

        @Test
        @DisplayName("Should set verification code expiration to 15 minutes from now when request is valid")
        void shouldSetCodeExpirationIn15Minutes_whenRequestIsValid() {
            // Act
            Instant before = Instant.now();
            userService.changeEmail(new UserChangeEmailDTO(RAW_PASSWORD, NEW_EMAIL), userId);
            Instant after = Instant.now();

            // Assert
            assertThat(userState.getChangeEmailVerificationCodeExpiresAt())
                    .isBetween(
                            before.plus(15, ChronoUnit.MINUTES),
                            after.plus(15, ChronoUnit.MINUTES)
                    );
        }

        @Test
        @DisplayName("Should keep the current email unchanged until the code is confirmed")
        void shouldKeepCurrentEmailUnchanged_whenRequestIsValid() {
            // Arrange
            String originalEmail = user.getEmail();

            // Act
            userService.changeEmail(new UserChangeEmailDTO(RAW_PASSWORD, NEW_EMAIL), userId);

            // Assert
            assertThat(user.getEmail()).isEqualTo(EMAIL);
        }

        @Test
        @DisplayName("Should return a message saying the code was sent and the email is only replaced after confirmation")
        void shouldReturnCodeSentMessage_whenRequestIsValid() {
            // Act
            MessageResponseDTO response = userService.changeEmail(new UserChangeEmailDTO(RAW_PASSWORD, NEW_EMAIL), userId);

            // Assert
            assertThat(response.message()).contains(EXPECTED_MESSAGE);
        }
    }
}
