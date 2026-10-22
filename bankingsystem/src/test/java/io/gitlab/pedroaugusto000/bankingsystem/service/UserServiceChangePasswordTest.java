package io.gitlab.pedroaugusto000.bankingsystem.service;

import io.gitlab.pedroaugusto000.bankingsystem.user.dto.UserChangePasswordDTO;
import io.gitlab.pedroaugusto000.bankingsystem.user.exception.InvalidCurrentPasswordException;
import io.gitlab.pedroaugusto000.bankingsystem.user.exception.SamePasswordException;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@DisplayName("UserService.changePassword")
public class UserServiceChangePasswordTest extends UserServiceTestBase{

    private final static String NEW_PASSWORD = "password123@";
    private static final String NEW_ENCODED_PASSWORD = "new-encoded-password";

    @Test
    @DisplayName("Should change user's password")
    void shouldChangeUserPassword() {
        // Arrange
        User user = newUser();
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(RAW_PASSWORD, ENCODED_PASSWORD)).thenReturn(true);
        when(passwordEncoder.matches(NEW_PASSWORD, ENCODED_PASSWORD)).thenReturn(false);
        when(passwordEncoder.encode(NEW_PASSWORD)).thenReturn(NEW_ENCODED_PASSWORD);

        // Act
        userService.changePassword(new UserChangePasswordDTO(RAW_PASSWORD, NEW_PASSWORD), userId);

        // Assert
        assertThat(user.getPasswordHash())
                .isEqualTo(NEW_ENCODED_PASSWORD)
                .isNotEqualTo(ENCODED_PASSWORD);
    }

    @Test
    @DisplayName("Should change the hash and invalidate sessions")
    void shouldChangeHashAndInvalidateSessions() {
        // Arrange
        User user = newUser();
        int versionBefore = user.getTokenVersion();

        // Act
        user.changePasswordHash("new-hash");

        // Assert
        assertAll(
                () -> assertThat(user.getTokenVersion()).isEqualTo(versionBefore + 1),
                () -> assertThat(user.getPasswordHash()).isEqualTo("new-hash")
        );
    }

    @Test
    @DisplayName("Should throw SamePasswordException when new password equals the current one")
    void shouldThrowWhenNewPasswordIsTheSame() {
        // Arrange
        UUID userId = UUID.randomUUID();
        User user = newUser();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(RAW_PASSWORD, ENCODED_PASSWORD)).thenReturn(true); // For pass InvalidCurrentPasswordException
        when(passwordEncoder.matches(NEW_PASSWORD, ENCODED_PASSWORD)).thenReturn(true);

        // Act + Assert
        assertThatThrownBy(
                () -> userService.changePassword(new UserChangePasswordDTO(RAW_PASSWORD, NEW_PASSWORD), userId))
                .isExactlyInstanceOf(SamePasswordException.class);

        verify(passwordEncoder, never()).encode(any());
        assertThat(user.getPasswordHash()).isEqualTo(ENCODED_PASSWORD);
    }

    @Test
    @DisplayName("Should throw InvalidCurrentPasswordException and not encode when current password is wrong")
    void shouldThrowWhenCurrentPasswordIsWrong() {
        User user = newUser();
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(RAW_PASSWORD, ENCODED_PASSWORD)).thenReturn(false);

        // Act + Assert
        assertThatThrownBy(
                () -> userService.changePassword(new UserChangePasswordDTO(RAW_PASSWORD, NEW_PASSWORD), userId))
                .isExactlyInstanceOf(InvalidCurrentPasswordException.class);


        verify(passwordEncoder, never()).encode(any());
        assertThat(user.getPasswordHash()).isEqualTo(ENCODED_PASSWORD);
    }

    // Private methods - Utils
    private User newUser() {
        return new User(CPF, NAME, EMAIL, ENCODED_PASSWORD);
    }
}
