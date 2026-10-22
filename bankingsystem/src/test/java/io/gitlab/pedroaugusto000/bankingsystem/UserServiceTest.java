package io.gitlab.pedroaugusto000.bankingsystem;

import io.gitlab.pedroaugusto000.bankingsystem.account.repository.AccountRepository;
import io.gitlab.pedroaugusto000.bankingsystem.application.dto.MessageResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.application.notification.NotificationService;
import io.gitlab.pedroaugusto000.bankingsystem.application.util.HashUtils;
import io.gitlab.pedroaugusto000.bankingsystem.user.dto.UserRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.User;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.UserSecurityState;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.enums.Status;
import io.gitlab.pedroaugusto000.bankingsystem.user.repository.SecurityStateRepository;
import io.gitlab.pedroaugusto000.bankingsystem.user.repository.UserRepository;
import io.gitlab.pedroaugusto000.bankingsystem.user.service.UserService;
import jakarta.mail.Message;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {


    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private NotificationService notificationService;
    @Mock private SecurityStateRepository securityStateRepository;
    @Mock private AccountRepository accountRepository;

    @InjectMocks
    private UserService userService;

    @Captor private ArgumentCaptor<User> userCaptor;
    @Captor private ArgumentCaptor<UserSecurityState> stateCaptor;
    @Captor private ArgumentCaptor<String> codeCaptor;

    //
    private static final String EXISTING_USER_EMAIL = "existing@email.com";

    private static final String EXPECTED_MESSAGE =
            "If the register is possible you'll receive an email with instructions.";

    private static final String CPF = "12345678900";
    private static final String NAME = "Pedro";
    private static final String EMAIL = "pedro@email.com";
    private static final String RAW_PASSWORD = "password123";
    private static final String ENCODED_PASSWORD = "encoded-password";

    @Test
    @DisplayName("Should return generic response")
    void shouldReturnGenericResponse() {
        // Act
        MessageResponseDTO response = createUserWithValidRequest();

        // Assert
        assertThat(response.message()).contains("If the register is possible");   // AJUSTA
    }

    @Test
    @DisplayName("Should save user with correct data and encoded password")
    void shouldSaveUserWithEncodedPassword() {
        // Act
        createUserWithValidRequest();

        // Assert
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();

        assertAll(
                () -> assertThat(savedUser.getCpf()).isEqualTo(CPF),
                () -> assertThat(savedUser.getName()).isEqualTo(NAME),
                () -> assertThat(savedUser.getEmail()).isEqualTo(EMAIL),
                () -> assertThat(savedUser.getPasswordHash())
                        .isEqualTo(ENCODED_PASSWORD)
                        .isNotEqualTo(RAW_PASSWORD),
                () -> assertThat(savedUser.getStatus()).isEqualTo(Status.PENDING_VERIFICATION)
        );
    }

    @Test
    @DisplayName("Should send activation email with a 6-digit code")
    void shouldSendActivationEmailWithSixDigitCode() {
        // Act
        createUserWithValidRequest();

        // Assert
        verify(notificationService).sendActivationEmail(eq(EMAIL), codeCaptor.capture());
        assertThat(codeCaptor.getValue()).matches("\\d{6}");
        verify(notificationService, never()).sendDuplicateRegistrationAlert(any());
    }

    @Test
    @DisplayName("Should save security state linked to the user with hash of the sent code")
    void shouldSaveSecurityStateWithCodeHashAndExpiration() {
        // Act
        createUserWithValidRequest();

        // Assert
        verify(userRepository).save(userCaptor.capture());
        verify(notificationService).sendActivationEmail(eq(EMAIL), codeCaptor.capture());
        verify(securityStateRepository).save(stateCaptor.capture());

        UserSecurityState state = stateCaptor.getValue();
        String sentCode = codeCaptor.getValue();

        assertAll(
                () -> assertThat(state.getUser()).isSameAs(userCaptor.getValue()),
                () -> assertThat(state.getVerificationCodeHash())
                        .isEqualTo(HashUtils.generateTokenHash(sentCode)),
                () -> assertThat(state.getVerificationCodeExpiresAt())
                        .isAfter(Instant.now())
                        .isBefore(Instant.now().plus(16, ChronoUnit.MINUTES))
        );
    }

    @Test
    @DisplayName("Should save user before security state and send email last")
    void shouldPersistUserBeforeStateAndNotifyLast() {
        // Act
        createUserWithValidRequest();

        // Assert
        InOrder inOrder = inOrder(userRepository, securityStateRepository, notificationService);
        inOrder.verify(userRepository).save(any());
        inOrder.verify(securityStateRepository).save(any());
        inOrder.verify(notificationService).sendActivationEmail(any(), any());
    }

    // Duplicated email
    @Test
    @DisplayName("Should return generic response and alert the request email when email is duplicated")
    void shouldAlertRequestEmailWhenEmailIsDuplicated() {
        // Arrange
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);

        // Act
        MessageResponseDTO response = userService.create(validRequest());

        // Assert
        assertThat(response.message()).contains(EXPECTED_MESSAGE);
        verify(notificationService).sendDuplicateRegistrationAlert(EMAIL);
        verify(userRepository, never()).findByCpf(any());
        verify(userRepository, never()).save(any());
        verify(securityStateRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
        verify(notificationService, never()).sendActivationEmail(any(), any());

    }

    @Test
    @DisplayName("Should alert the EXISTING user's email (not the request's) when CPF is duplicated")
    void shouldAlertExistingUserEmailWhenCpfIsDuplicated() {
        // Arrange
        when(userRepository.findByCpf(CPF))
                .thenReturn(Optional.of(existingUserWithEmail(EXISTING_USER_EMAIL)));

        // Act
        MessageResponseDTO response = userService.create(validRequest());

        // Assert
        assertThat(response.message()).contains(EXPECTED_MESSAGE);
        verify(notificationService).sendDuplicateRegistrationAlert(EXISTING_USER_EMAIL);
        verify(notificationService, never()).sendDuplicateRegistrationAlert(EMAIL);
        verify(userRepository, never()).save(any());
        verify(securityStateRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
        verify(notificationService, never()).sendActivationEmail(any(), any());
    }

    @Test
    @DisplayName("Should send only one alert (to the request email) when email and CPF are both duplicated")
    void shouldSendOnlyOneAlertWhenEmailAndCpfAreDuplicated() {
        // Arrange
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);

        // Act
        userService.create(validRequest());

        // Assert
        verify(notificationService, times(1)).sendDuplicateRegistrationAlert(any());
        verify(notificationService).sendDuplicateRegistrationAlert(EMAIL);
        verify(userRepository, never()).findByCpf(any());
        verifyNoMoreInteractions(notificationService);
    }

    @Test
    @DisplayName("Should return the same response in success, duplicated email and duplicated CPF")
    void shouldReturnIdenticalResponseInAllScenarios() {
        // Scenario 1: success
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(ENCODED_PASSWORD);
        MessageResponseDTO success = userService.create(validRequest());

        // Scenario 2: duplicated email
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);
        MessageResponseDTO duplicatedEmail = userService.create(validRequest());

        // Scenario 3: duplicated CPF (email is new)
        when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
        when(userRepository.findByCpf(CPF))
                .thenReturn(Optional.of(existingUserWithEmail(EXISTING_USER_EMAIL)));
        MessageResponseDTO duplicatedCpf = userService.create(validRequest());

        // Assert
        assertAll(
                () -> assertThat(success.message()).isEqualTo(EXPECTED_MESSAGE),
                () -> assertThat(duplicatedEmail.message()).isEqualTo(EXPECTED_MESSAGE),
                () -> assertThat(duplicatedCpf.message()).isEqualTo(EXPECTED_MESSAGE)
        );
    }

    // Private methods - UTILS
    private UserRequestDTO validRequest() {
        return new UserRequestDTO(CPF, NAME, EMAIL, RAW_PASSWORD);
    }

    private User existingUserWithEmail(String email) {
        return new User(CPF, "Existing", email, "any-hash");
    }

    private MessageResponseDTO createUserWithValidRequest() {
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(ENCODED_PASSWORD);
        return userService.create(validRequest());
    }
}
