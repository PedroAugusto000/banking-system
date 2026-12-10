package io.gitlab.pedroaugusto000.bankingsystem.user.service;

import io.gitlab.pedroaugusto000.bankingsystem.application.dto.MessageResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.application.exception.ResourceNotFoundException;
import io.gitlab.pedroaugusto000.bankingsystem.common.util.HashUtils;
import io.gitlab.pedroaugusto000.bankingsystem.user.dto.VerificationCodeEmailChangeDTO;
import io.gitlab.pedroaugusto000.bankingsystem.user.exception.*;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.User;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.UserSecurityState;
import org.assertj.core.api.ThrowableAssert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("UserService.confirmChangeEmail")
public class UserServiceChangeEmailConfirmTest extends UserServiceTestBase {

    private static final Instant FIXED_NOW = Instant.parse("2026-01-01T10:00:00Z");

    private static final String RAW_CODE = "123456";
    private static final String WRONG_CODE = "654321";
    private static final String PENDING_EMAIL = "new@email.com";

    private static final int MAX_CONFIRM_ATTEMPTS = 5;

    private User user;
    private UserSecurityState state;
    private UUID userId;

    // ---------- Helpers ----------

    private void givenUserAndStateExist() {
        user = newUser();
        userId = user.getId();
        state = newUserState(user);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(securityStateRepository.findById(userId)).thenReturn(Optional.of(state));
    }

    private void givenPendingChange(String rawCode, Instant expiresAt) {
        ReflectionTestUtils.setField(state, "pendingEmailChange", PENDING_EMAIL);
        ReflectionTestUtils.setField(state, "changeEmailVerificationCodeHash",
                HashUtils.generateTokenHash(rawCode));
        ReflectionTestUtils.setField(state, "changeEmailVerificationCodeExpiresAt", expiresAt);
    }

    private ThrowableAssert.ThrowingCallable confirmWith(String code) {
        return () -> userService.confirmChangeEmail(new VerificationCodeEmailChangeDTO(code), userId);
    }

    private ThrowableAssert.ThrowingCallable confirmChangeEmail() {
        return confirmWith(RAW_CODE);
    }

    // ---------- Happy path ----------

    @Nested
    @DisplayName("when request is valid")
    class WhenRequestIsValid {

        private VerificationCodeEmailChangeDTO requestDTO;

        @BeforeEach
        void setUp() {
            givenUserAndStateExist();
            givenPendingChange(RAW_CODE, FIXED_NOW.plus(5, ChronoUnit.MINUTES));
            requestDTO = new VerificationCodeEmailChangeDTO(RAW_CODE);
        }

        @Test
        @DisplayName("Should change the user's email to the pendingEmail")
        void shouldChangeUserEmailToPendingEmail() {
            userService.confirmChangeEmail(requestDTO, userId);

            assertThat(user.getEmail()).isEqualTo(PENDING_EMAIL);
        }

        @Test
        @DisplayName("Should clear the pending email change")
        void shouldClearPendingEmailChange() {
            userService.confirmChangeEmail(requestDTO, userId);

            assertThat(state.getEmailChangePendingEmail()).isNull();
        }

        @Test
        @DisplayName("Should send the email change alert to the old email")
        void shouldSendEmailChangeAlertToOldEmail() {
            userService.confirmChangeEmail(requestDTO, userId);

            verify(notificationService, times(1)).sendEmailChangeAlert(EMAIL);
            verify(notificationService, never()).sendEmailChangeAlert(PENDING_EMAIL);
        }

        @Test
        @DisplayName("Should return MessageResponseDTO with the message \"Email changed successfully.\"")
        void shouldReturnSuccessMessageResponseDTO() {
            MessageResponseDTO response = userService.confirmChangeEmail(requestDTO, userId);

            assertThat(response.message()).contains("Email changed successfully.");
        }

        @Test
        @DisplayName("Should accept the code when now is exactly equal to expiresAt")
        void shouldAcceptCodeWhenNowIsExactlyEqualToExpiresAt() {
            ReflectionTestUtils.setField(state, "changeEmailVerificationCodeExpiresAt", FIXED_NOW);

            userService.confirmChangeEmail(requestDTO, userId);

            assertThat(user.getEmail()).isEqualTo(PENDING_EMAIL);
        }
    }

    // ---------- Unhappy path ----------

    @Nested
    @DisplayName("when request is invalid")
    class WhenRequestIsInvalid {

        @Test
        @DisplayName("Should throw ResourceNotFoundException when the user does not exist")
        void shouldThrowResourceNotFoundExceptionWhenUserDoesNotExist() {
            user = newUser();
            userId = user.getId();

            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            assertThatThrownBy(confirmChangeEmail())
                    .isExactlyInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("User Not Found.");
        }

        @Test
        @DisplayName("Should throw ResourceNotFoundException when the security state does not exist")
        void shouldThrowResourceNotFoundExceptionWhenSecurityStateDoesNotExist() {
            user = newUser();
            userId = user.getId();

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(securityStateRepository.findById(userId)).thenReturn(Optional.empty());

            assertThatThrownBy(confirmChangeEmail())
                    .isExactlyInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("User Security State Not Found.");
        }

        @Test
        @DisplayName("Should throw ChangeEmailConfirmBlockedException when confirmation is blocked")
        void shouldThrowWhenConfirmationIsBlocked() {
            givenUserAndStateExist();
            ReflectionTestUtils.setField(state, "changeEmailConfirmBlockedUntil",
                    FIXED_NOW.plus(Duration.ofMinutes(5)));

            assertThatThrownBy(confirmChangeEmail())
                    .isExactlyInstanceOf(ChangeEmailConfirmBlockedException.class)
                    .hasMessage("Too many invalid codes. Try again later.");
        }

        @Test
        @DisplayName("Should throw NoPendingEmailChangeException when there is no pending email change")
        void shouldThrowNoPendingEmailChangeExceptionWhenNothingIsPending() {
            givenUserAndStateExist();

            assertThatThrownBy(confirmChangeEmail())
                    .isExactlyInstanceOf(NoPendingEmailChangeException.class)
                    .hasMessage("There is no pending email change to confirm.");
        }

        @Test
        @DisplayName("Should throw ExpiredCodeException when now is after expiresAt")
        void shouldThrowExpiredCodeExceptionWhenNowIsAfterExpiresAt() {
            givenUserAndStateExist();
            givenPendingChange(RAW_CODE, FIXED_NOW.minus(Duration.ofMinutes(5)));

            assertThatThrownBy(confirmChangeEmail())
                    .isExactlyInstanceOf(ExpiredCodeException.class)
                    .hasMessage("The confirmation code has expired. Request a new one.");

            assertThat(state.getEmailConfirmLimiterAttempts()).isZero();
        }

        @Test
        @DisplayName("Should throw EmailAlreadyInUseException when the pending email already exists")
        void shouldThrowEmailAlreadyInUseExceptionWhenPendingEmailExists() {
            givenUserAndStateExist();
            givenPendingChange(RAW_CODE, FIXED_NOW.plus(Duration.ofMinutes(5)));

            when(userRepository.existsByEmail(PENDING_EMAIL)).thenReturn(true);

            assertThatThrownBy(confirmChangeEmail())
                    .isExactlyInstanceOf(EmailAlreadyInUseException.class)
                    .hasMessage("This email is already in use by another account.");

            assertThat(user.getEmail()).isNotEqualTo(PENDING_EMAIL);
            verify(notificationService, never()).sendEmailChangeAlert(any());
        }

        @Nested
        @DisplayName("when code is incorrect")
        class WhenCodeIsIncorrect {

            @BeforeEach
            void setUp() {
                givenUserAndStateExist();

                givenPendingChange(RAW_CODE, FIXED_NOW.plus(Duration.ofMinutes(5)));
            }

            @Test
            @DisplayName("Should throw InvalidCodeEmailChangeException and register the failed attempt")
            void shouldThrowInvalidCodeEmailChangeExceptionWhenHashDoesNotMatch() {
                assertThatThrownBy(confirmWith(WRONG_CODE))
                        .isExactlyInstanceOf(InvalidCodeEmailChangeException.class)
                        .hasMessage("The confirmation code is invalid.");

                assertAll(
                        () -> assertThat(state.getEmailConfirmLimiterAttempts()).isEqualTo(1),
                        () -> assertThat(user.getEmail()).isNotEqualTo(PENDING_EMAIL)
                );

                verify(notificationService, never()).sendEmailChangeAlert(any());
            }

            @Test
            @DisplayName("Should block confirmation after reaching the max number of invalid attempts")
            void shouldBlockConfirmationAfterMaxInvalidAttempts() {
                for (int i = 0; i < MAX_CONFIRM_ATTEMPTS; i++) {
                    assertThatThrownBy(confirmWith(WRONG_CODE))
                            .isExactlyInstanceOf(InvalidCodeEmailChangeException.class);
                }

                Instant blockedUntil = (Instant) ReflectionTestUtils
                        .getField(state, "changeEmailConfirmBlockedUntil");

                assertThat(blockedUntil).isAfter(FIXED_NOW);

                assertThatThrownBy(confirmChangeEmail())
                        .isExactlyInstanceOf(ChangeEmailConfirmBlockedException.class);

                assertThat(user.getEmail()).isNotEqualTo(PENDING_EMAIL);
            }
        }
    }
}