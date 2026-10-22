package io.gitlab.pedroaugusto000.bankingsystem.service;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.ResourceNotFoundException;
import io.gitlab.pedroaugusto000.bankingsystem.user.dto.UserResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.user.dto.UserUpdateDTO;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("UserService.updateUserProfile")
public class UserServiceUpdateUserProfileTest extends UserServiceTestBase{

    private static final String NEW_NAME = "New name";

    @Test
    @DisplayName("Should update the name and save the user")
    void shouldUpdateNameAndSave() {
        // Arrange
        User user = newUser();
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        // Act
        UserResponseDTO response = userService.updateUserProfile(new UserUpdateDTO(NEW_NAME), userId);

        // Assert
        verify(userRepository).save(user);
        assertAll(
                () -> assertThat(user.getName()).isEqualTo(NEW_NAME),
                () -> assertThat(response).isEqualTo(UserResponseDTO.from(user))
        );
    }

    @Test
    @DisplayName("Should throw not found and don't save when user does not exist")
    void shouldThrowAndNotSaveWhenUserNotFound() {
        //Assert
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // Act + Assert

        assertThatThrownBy(
                () -> userService.updateUserProfile(new UserUpdateDTO("New name"), userId)
        ).isExactlyInstanceOf(ResourceNotFoundException.class);

        verify(userRepository, never()).save(any());
    }

    // Private methods - Utils
    private User newUser() {
        return new User(CPF, NAME, EMAIL, ENCODED_PASSWORD);
    }
}
