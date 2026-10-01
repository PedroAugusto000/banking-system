package io.gitlab.pedroaugusto000.bankingsystem.auth.service;

import io.gitlab.pedroaugusto000.bankingsystem.auth.dto.LoginRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.dto.LoginResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.exception.InvalidCredentialsException;
import io.gitlab.pedroaugusto000.bankingsystem.auth.exception.UserLockedException;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.User;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.UserSecurityState;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.enums.Status;
import io.gitlab.pedroaugusto000.bankingsystem.user.repository.SecurityStateRepository;
import io.gitlab.pedroaugusto000.bankingsystem.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final SecurityStateRepository securityStateRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            SecurityStateRepository securityStateRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.securityStateRepository = securityStateRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(noRollbackFor = {InvalidCredentialsException.class, UserLockedException.class})
    public LoginResponseDTO login(LoginRequestDTO dto) {
        // 1. Look up user by CPF
        User user = userRepository.findByCpf(dto.cpf()).orElse(null);

        // If user does not exist, reject with INVALID_CREDENTIALS to prevent CPF enumeration
        if (user == null) {
            throw new InvalidCredentialsException();
        }

        // 2. Fetch or create UserSecurityState
        UserSecurityState securityState = securityStateRepository.findById(user.getId())
                .orElseGet(() -> securityStateRepository.save(new UserSecurityState(user)));

        // 3. Check if account is currently locked
        if (securityState.isLocked()) {
            long remainingSeconds = Duration.between(Instant.now(), securityState.getLockedUntil()).getSeconds();
            if (remainingSeconds < 1) {
                remainingSeconds = 1;
            }
            long remainingMinutes = Math.max(1, (long) Math.ceil(remainingSeconds / 60.0));
            throw new UserLockedException(remainingSeconds, remainingMinutes);
        }

        // Auto-unlock if lock period has elapsed
        if (securityState.hasExpiredLock()) {
            securityState.resetFailedAttempts();
        }

        // 4. Validate credentials and ACTIVE status
        String password = dto.password();
        boolean passwordMatches = password != null && passwordEncoder.matches(password, user.getPasswordHash());
        boolean isActive = user.getStatus() == Status.ACTIVE;

        if (!passwordMatches || !isActive) {
            securityState.incrementFailedAttempts();

            // Lock policy: 5 consecutive failed attempts -> locked for 15 minutes
            if (securityState.getFailedLoginAttempts() >= 5) {
                long lockMinutes = 15;
                Instant lockedUntil = Instant.now().plus(Duration.ofMinutes(lockMinutes));
                securityState.lockUntil(lockedUntil);
                securityStateRepository.save(securityState);

                throw new UserLockedException(lockMinutes * 60, lockMinutes);
            }

            securityStateRepository.save(securityState);
            throw new InvalidCredentialsException();
        }

        // 5. Successful authentication: reset failed attempts counter
        if (securityState.getFailedLoginAttempts() > 0) {
            securityState.resetFailedAttempts();
            securityStateRepository.save(securityState);
        }

        // 6. Generate access and refresh tokens
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getTokenVersion());
        String refreshToken = jwtService.generateRefreshToken(user.getId(), user.getTokenVersion());

        return new LoginResponseDTO(
                accessToken,
                refreshToken,
                user.getId(),
                jwtService.getAccessTokenExpirationSeconds(),
                jwtService.getRefreshTokenExpirationSeconds()
        );
    }
}
