package io.gitlab.pedroaugusto000.bankingsystem.auth.service;

import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import io.gitlab.pedroaugusto000.bankingsystem.application.config.ClockConfig;
import io.gitlab.pedroaugusto000.bankingsystem.auth.dto.LoginRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.dto.LoginResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.dto.RefreshRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.dto.RefreshResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.exception.InvalidAccessTokenException;
import io.gitlab.pedroaugusto000.bankingsystem.auth.exception.InvalidCredentialsException;
import io.gitlab.pedroaugusto000.bankingsystem.auth.exception.InvalidRefreshTokenException;
import io.gitlab.pedroaugusto000.bankingsystem.auth.exception.UserLockedException;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.User;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.UserSecurityState;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.enums.Status;
import io.gitlab.pedroaugusto000.bankingsystem.user.repository.SecurityStateRepository;
import io.gitlab.pedroaugusto000.bankingsystem.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final SecurityStateRepository securityStateRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock clock;

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    public AuthService(
            UserRepository userRepository,
            SecurityStateRepository securityStateRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService, Clock clock
    ) {
        this.userRepository = userRepository;
        this.securityStateRepository = securityStateRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.clock = clock;
    }

    @Transactional(noRollbackFor = {InvalidCredentialsException.class, UserLockedException.class})
    public LoginResponseDTO login(LoginRequestDTO dto) {
        Instant now = Instant.now(clock);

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
        if (securityState.isLocked(now)) {
            long remainingSeconds = Duration.between(now, securityState.getLockedUntil()).getSeconds();
            if (remainingSeconds < 1) {
                remainingSeconds = 1;
            }
            long remainingMinutes = Math.max(1, (long) Math.ceil(remainingSeconds / 60.0));
            throw new UserLockedException(remainingSeconds, remainingMinutes);
        }

        // Auto-unlock if lock period has elapsed
        if (securityState.hasExpiredLock(now)) {
            securityState.resetFailedAttempts();
        }

        // 4. Validate credentials and ACTIVE status
        String password = dto.password();
        boolean passwordMatches = passwordEncoder.matches(password, user.getPasswordHash());
        boolean isActive = user.getStatus() == Status.ACTIVE;

        if (!passwordMatches || !isActive) {
            securityState.incrementFailedAttempts();

            // Lock policy: 5 consecutive failed attempts -> locked for 15 minutes
            if (securityState.getFailedLoginAttempts() >= 5) {
                long lockMinutes = 15;
                Instant lockedUntil = now.plus(Duration.ofMinutes(lockMinutes));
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

    @Transactional(readOnly = true)
    public RefreshResponseDTO refreshToken(RefreshRequestDTO requestDTO) {
        DecodedJWT jwt = decodeRefreshToken(requestDTO.refreshToken());

        UUID userId = parseUserId(jwt);
        Integer tokenVersion = jwt.getClaim("tokenVersion").asInt();

        User user = userRepository.findById(userId)
                .orElseThrow(() -> reject("user not found: " + userId));

        if (user.getStatus() != Status.ACTIVE) {
            throw reject("user not active: " + userId);
        }

        if (!Objects.equals(user.getTokenVersion(), tokenVersion)) {
            throw reject("token revoked (version mismatch): " + userId);
        }

        String newAccessToken = jwtService.generateAccessToken(user.getId(), user.getTokenVersion());
        String newRefreshToken = jwtService.generateRefreshToken(user.getId(), user.getTokenVersion());

        return new RefreshResponseDTO(
                newAccessToken,
                newRefreshToken,
                user.getId(),
                jwtService.getAccessTokenExpirationSeconds(),
                jwtService.getRefreshTokenExpirationSeconds()
        );
    }

    @Transactional
    public void logout(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new InvalidAccessTokenException());

        user.invalidateSessions();
    }

    // Private Methods - Util
    private DecodedJWT decodeRefreshToken(String token) {
        DecodedJWT jwt;
        try {
            jwt = jwtService.tokenValidation(token);
        } catch (JWTVerificationException | IllegalArgumentException e) {
            throw reject("invalid signature/expired/malformed");
        }
        if (!"REFRESH".equals(jwt.getClaim("type").asString())) {
            throw reject("wrong token type");
        }
        return jwt;
    }

    private UUID parseUserId(DecodedJWT jwt) {
        try {
            return UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw reject("invalid subject");
        }
    }

    private InvalidRefreshTokenException reject(String reason) {
        log.debug("Refresh rejected: {}", reason);
        return new InvalidRefreshTokenException();
    }
}
