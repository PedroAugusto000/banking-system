package io.gitlab.pedroaugusto000.bankingsystem.auth.service;

import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import io.gitlab.pedroaugusto000.bankingsystem.auth.dto.LoginRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.dto.LoginResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.dto.RefreshRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.dto.RefreshResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.exception.InvalidCredentialsException;
import io.gitlab.pedroaugusto000.bankingsystem.auth.exception.UserLockedException;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.User;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.UserSecurityState;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.enums.Status;
import io.gitlab.pedroaugusto000.bankingsystem.user.repository.SecurityStateRepository;
import io.gitlab.pedroaugusto000.bankingsystem.user.repository.UserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    @Transactional
    public RefreshResponseDTO refreshToken(RefreshRequestDTO requestDTO) {

        // Assignature validation and validate refreshToken expiration
        DecodedJWT jwt;
        try {
            jwt = jwtService.tokenValidation(requestDTO.refreshToken());
        } catch (JWTVerificationException | IllegalArgumentException e) {
            throw new InvalidCredentialsException("Invalid or expired refresh token.");
        }

        // Token type it's refresh?
        String tokenType = jwt.getClaim("type").asString();
        if (!"REFRESH".equals(tokenType)) {
            throw new InvalidCredentialsException("Invalid token type.");
        }

        // Extracting data for token
        UUID userId;
        try {
            userId = UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException e) {
            throw new InvalidCredentialsException("Invalid token subject.");
        }

        // Takes the Token Version from jwt
        Integer tokenVersion = jwt.getClaim("tokenVersion").asInt();

        // Search user in the database
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new InvalidCredentialsException("User not found."));

        // Validate if the user is active
        if (user.getStatus() != Status.ACTIVE) {
            throw new InvalidCredentialsException("User is not active.");
        }

        // Validate the tokenVersion | Revoke old sessions
        if (!Objects.equals(user.getTokenVersion(), tokenVersion)) {
            throw new InvalidCredentialsException("Token has been revoked.");
        }

        // Verify if the users account is blocked
        UserSecurityState securityState = securityStateRepository.findById(user.getId()).orElse(null);
        if (securityState != null && securityState.isLocked()) {
            long remainingSeconds = Duration.between(Instant.now(), securityState.getLockedUntil()).getSeconds();
            if (remainingSeconds < 1) {
                remainingSeconds = 1;
            }
            long remainingMinutes = Math.max(1, (long) Math.ceil(remainingSeconds / 60.0));
            throw new UserLockedException(remainingSeconds, remainingMinutes);
        }

        // Finally generate a new accessToken if everything it's ok
        user.invalidateSessions();
        String newAccessToken = jwtService.generateAccessToken(user.getId(), user.getTokenVersion());


        return new RefreshResponseDTO(
                newAccessToken,
                user.getId(),
                jwtService.getAccessTokenExpirationSeconds()
        );
    }

    @Transactional
    public void logout(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new InvalidCredentialsException("User not found."));

        user.invalidateSessions();
        userRepository.save(user);
        SecurityContextHolder.clearContext();
    }
}
