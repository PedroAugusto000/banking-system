package io.gitlab.pedroaugusto000.bankingsystem.service;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.ResourceNotFoundException;
import io.gitlab.pedroaugusto000.bankingsystem.user.dto.UserResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@DisplayName("UserService.getCurrentUserProfile")
public class UserServiceGetCurrentUserProfileTest extends UserServiceTestBase {

    @Test
    @DisplayName("Should return the profile of the user found")
    void shouldReturnProfileWhenUserExists() {
        // Arrange
        User user = newUser();
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        // Act
        UserResponseDTO response = userService.getCurrentUserProfile(userId);

        // Assert
        assertThat(response).isEqualTo(UserResponseDTO.from(user));
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when user does not exist")
    void shouldThrowWhenUserNotFound() {
        // Arrange
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // Act + Assert
        assertThatThrownBy(() -> userService.getCurrentUserProfile(userId))
                .isExactlyInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User Not Found.");
    }

    // Private methods - Utils
    private User newUser() {
        return new User(CPF, NAME, EMAIL, ENCODED_PASSWORD);
    }
}
