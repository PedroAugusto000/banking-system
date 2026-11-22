package io.gitlab.pedroaugusto000.bankingsystem.user.service;

import io.gitlab.pedroaugusto000.bankingsystem.application.dto.MessageResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.application.exception.ResourceNotFoundException;
import io.gitlab.pedroaugusto000.bankingsystem.application.util.HashUtils;
import io.gitlab.pedroaugusto000.bankingsystem.user.dto.UserChangeEmailDTO;
import io.gitlab.pedroaugusto000.bankingsystem.user.exception.ChangeEmailBlockedException;
import io.gitlab.pedroaugusto000.bankingsystem.user.exception.EmailAlreadyInUseException;
import io.gitlab.pedroaugusto000.bankingsystem.user.exception.InvalidCurrentPasswordException;
import io.gitlab.pedroaugusto000.bankingsystem.user.exception.SameEmailException;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.User;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.UserSecurityState;
import org.assertj.core.api.ThrowableAssert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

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
            userService.changeEmail(new UserChangeEmailDTO(RAW_PASSWORD, NEW_EMAIL), userId);

            // Assert
            assertThat(userState.getChangeEmailVerificationCodeExpiresAt())
                    .isEqualTo(clock.instant().plus(15, ChronoUnit.MINUTES));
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

    @Nested
    @DisplayName("when request is invalid")
    class WhenRequestIsInvalid {

        private User user;
        private UUID userId;
        private UserSecurityState userState;

        @Test
        @DisplayName("Should throw ResourceNotFoundException and not query security state when user does not exist")
        void shouldThrowResourceNotFound_whenUserDoesNotExist() {
            // Arrange
            userId = UUID.randomUUID();
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            // Act + Assert
            assertThatThrownBy(changeEmailTo(NEW_EMAIL))
                    .isExactlyInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("User Not Found.");

            // verify(securityStateRepository, never()).findById(any());
            verifyNoInteractions(securityStateRepository);
        }

        @Test
        @DisplayName("Should throw ResourceNotFoundException with security state message")
        void shouldThrowResourceNotFound_whenSecurityStateDoesNotExist() {
            // Arrange
            user = newUser();
            userId = user.getId();

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(securityStateRepository.findById(user.getId())).thenReturn(Optional.empty());

            // Act + Assert
            assertThatThrownBy(
                    changeEmailTo(NEW_EMAIL))
                    .isExactlyInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("User Security State Not Found.");
        }

        @Test
        @DisplayName("Should throw the block exception when email change is blocked")
        void shouldThrowBlockException_whenBlocked() {
            // Arrange
            givenUserAndStateExist();

            ReflectionTestUtils.setField(userState, "changeEmailBlockedUntil", Instant.now().plus(5, ChronoUnit.MINUTES));

            // Act
            assertThatThrownBy(
                    changeEmailTo(NEW_EMAIL))
                    .isExactlyInstanceOf(ChangeEmailBlockedException.class);

            verifyNoInteractions(passwordEncoder);
        }

        @Test
        @DisplayName("Should throw InvalidCurrentPasswordException and register the failure")
        void shouldThrowInvalidCurrentPassword_whenPasswordIsWrong() {
            // Arrange
            givenUserAndStateExist();
            givenPasswordIs(false);

            // Act + Assert
            assertThatThrownBy(
                    changeEmailTo(NEW_EMAIL))
                    .isExactlyInstanceOf(InvalidCurrentPasswordException.class);

            assertThat(userState.getChangeEmailRequestAttempts()).isEqualTo(1);
        }

        @Test
        @DisplayName("Should keep current email unchanged and send no code when password is wrong")
        void shouldKeepEmailAndSendNoCode_whenPasswordIsWrong() {
            // Arrange
            givenUserAndStateExist();
            givenPasswordIs(false);

            // Act
            assertThatThrownBy(
                    changeEmailTo(NEW_EMAIL))
                    .isExactlyInstanceOf(InvalidCurrentPasswordException.class);

            // Assert
            assertThat(user.getEmail()).isEqualTo(EMAIL);
            assertThat(userState.getPendingEmailChange()).isNull();
            assertThat(userState.getChangeEmailVerificationCodeHash()).isNull();
            verifyNoInteractions(notificationService);
        }

        @Test
        @DisplayName("Should throw SameEmailException and if the email is already in use")
        void shouldThrowSameEmail_whenNewEmailEqualsCurrent() {
            // Arrange
            givenUserAndStateExist();
            givenPasswordIs(true);

            // Act
            assertThatThrownBy(
                    changeEmailTo(EMAIL))
                    .isExactlyInstanceOf(SameEmailException.class);

            verify(userRepository, never()).existsByEmail(any());
        }

        @Test
        @DisplayName("Should throw EmailAlreadyInUseException and not store pending email and send code")
        void shouldThrowEmailAlreadyInUse_whenEmailExists() {
            // Arrange
            givenUserAndStateExist();
            givenPasswordIs(true);
            when(userRepository.existsByEmail(NEW_EMAIL)).thenReturn(true);

            assertThatThrownBy(
                    changeEmailTo(NEW_EMAIL))
                    .isExactlyInstanceOf(EmailAlreadyInUseException.class);

            assertThat(user.getEmail()).isEqualTo(EMAIL);
            assertThat(userState.getPendingEmailChange()).isNull();
            assertThat(userState.getChangeEmailVerificationCodeHash()).isNull();
            assertThat(userState.getChangeEmailVerificationCodeExpiresAt()).isNull();
            verifyNoInteractions(notificationService);
        }

        private void givenUserAndStateExist() {
            user = newUser();
            userId = user.getId();
            userState = newUserState(user);

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(securityStateRepository.findById(userId)).thenReturn(Optional.of(userState));
        }

        private void givenPasswordIs(boolean matches) {
            when(passwordEncoder.matches(RAW_PASSWORD, ENCODED_PASSWORD)).thenReturn(matches);
        }

        private ThrowableAssert.ThrowingCallable changeEmailTo(String newEmail) {
            return () -> userService.changeEmail(new UserChangeEmailDTO(RAW_PASSWORD, newEmail), userId);
        }
    }
}
