package io.gitlab.pedroaugusto000.bankingsystem;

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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BankingsystemApplicationTestsP {

	@Mock private UserRepository userRepository;
	@Mock private PasswordEncoder passwordEncoder;
	@Mock private SecurityStateRepository stateRepository;
	@Mock private NotificationService notificationService;

	@InjectMocks
	private UserService userService;

	@Captor	private ArgumentCaptor<User> userCaptor;
	@Captor private ArgumentCaptor<String> codeCaptor;
	@Captor private ArgumentCaptor<UserSecurityState> stateCaptor;

	private static final String CPF = "080042041112";
	private static final String NAME = "Pedro Augusto";
	private static final String EMAIL = "pedro@gmail.com";
	private static final String PASSWORD = "senha123";
	public static final String ENCODED_PASSWORD = "encoded-password";

	UserRequestDTO request = new UserRequestDTO(
			CPF,
			NAME,
			EMAIL,
			PASSWORD);

	@Test
	@DisplayName("Deve retornar generic response")
	void deveRetornarGenericResponse() {
		// Arrange - Leia: "quando alguém chamar .encode devolve encoded-password"
		when(passwordEncoder.encode("senha123")).thenReturn(ENCODED_PASSWORD);
		// Act
		MessageResponseDTO resposta = userService.create(request);

		// Assert
		assertThat(resposta.message()).contains("If the register is possible");
	}

	@Test
	@DisplayName("Deve salvar usuário com senha codificada")
	void deveSalvarUsuarioComSenhaCodificada() {
		// Arrange
		when(passwordEncoder.encode(PASSWORD)).thenReturn(ENCODED_PASSWORD);

		// Act
		userService.create(request);

		// Assert
		verify(userRepository).save(userCaptor.capture());
		User userSalvo = userCaptor.getValue();

		assertAll(
				() -> assertThat(userSalvo.getCpf()).isEqualTo(CPF),
				() -> assertThat(userSalvo.getName()).isEqualTo(NAME),
				() -> assertThat(userSalvo.getEmail()).isEqualTo(EMAIL),
				() -> assertThat(userSalvo.getPasswordHash())
						.isEqualTo(ENCODED_PASSWORD)
						.isNotEqualTo(PASSWORD),
				() -> assertThat(userSalvo.getStatus()).isEqualTo(Status.PENDING_VERIFICATION)
		);
	}


	@Test
	@DisplayName("Deve enviar email com código de 6 dígitos")
	void deveEnviarEmailComCodigoDeSeisDigitos() {
		// Arrange
		when(passwordEncoder.encode(PASSWORD)).thenReturn(ENCODED_PASSWORD);

		// Act
		userService.create(request);

		// Assert
		verify(notificationService).sendActivationEmail(eq(EMAIL), codeCaptor.capture());
		assertThat(codeCaptor.getValue()).matches("\\d{6}");
		verify(notificationService, never()).sendDuplicateRegistrationAlert(any());
	}

	@Test
	@DisplayName("Deve salvar SecurityState com código hash e tempo de expiração")
	void deveSalvarSecurityStateCodigoHashETempoExpiracao() {
		// Arrange
		when(passwordEncoder.encode(PASSWORD)).thenReturn(ENCODED_PASSWORD);

		// Act
		userService.create(request);

		// Assert
		verify(userRepository).save(userCaptor.capture());
		verify(notificationService).sendActivationEmail(eq(EMAIL), codeCaptor.capture());
		verify(stateRepository).save(stateCaptor.capture());

		UserSecurityState state = stateCaptor.getValue();

		assertAll(
				() -> assertThat(state.getUser()).isSameAs(userCaptor.getValue()),
				() -> assertThat(state.getVerificationCodeHash()).isEqualTo(HashUtils.generateTokenHash(codeCaptor.getValue())),
				() -> assertThat(state.getVerificationCodeExpiresAt())
						.isAfter(Instant.now())
						.isBefore(Instant.now().plus(16, ChronoUnit.MINUTES))

		);
	}



}
