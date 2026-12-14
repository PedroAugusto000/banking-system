package io.gitlab.pedroaugusto000.bankingsystem.user.service;

import io.gitlab.pedroaugusto000.bankingsystem.account.model.Account;
import io.gitlab.pedroaugusto000.bankingsystem.account.model.enums.AccountStatus;
import io.gitlab.pedroaugusto000.bankingsystem.account.repository.AccountRepository;
import io.gitlab.pedroaugusto000.bankingsystem.application.dto.MessageResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.application.exception.ResourceNotFoundException;
import io.gitlab.pedroaugusto000.bankingsystem.application.notification.NotificationService;
import io.gitlab.pedroaugusto000.bankingsystem.common.util.HashUtils;
import io.gitlab.pedroaugusto000.bankingsystem.user.dto.*;
import io.gitlab.pedroaugusto000.bankingsystem.user.exception.*;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.User;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.UserSecurityState;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.enums.Status;
import io.gitlab.pedroaugusto000.bankingsystem.user.repository.SecurityStateRepository;
import io.gitlab.pedroaugusto000.bankingsystem.user.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;
    private final SecurityStateRepository securityStateRepository;
    private final AccountRepository accountRepository;

    public static final MessageResponseDTO GENERIC_RESPONSE = new MessageResponseDTO("If the register is possible you'll receive an email with instructions.");

    private static final long CHANGE_EMAIL_VERIFICATION_CODE_EXPIRES_IN_MINUTES = 15;

    private static final SecureRandom RANDOM = new SecureRandom();
    private final Clock clock;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, NotificationService notificationService, SecurityStateRepository securityStateRepository, AccountRepository accountRepository, Clock clock) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
        this.securityStateRepository = securityStateRepository;
        this.accountRepository = accountRepository;
        this.clock = clock;
    }

    // User Registration
    @Transactional
    public MessageResponseDTO create(UserRequestDTO userRequestDTO) {

        String email = userRequestDTO.email();

        if(notifyIfDuplicate(userRequestDTO, email)) {
            return GENERIC_RESPONSE;
        }

        Optional<User> existByCpf = userRepository.findByCpf(userRequestDTO.cpf());

        if (existByCpf.isPresent()) {
            String emailCpf = existByCpf.get().getEmail();
            notificationService.sendDuplicateRegistrationAlert(emailCpf);
            return GENERIC_RESPONSE;
        }

        User user = new User(
                userRequestDTO.cpf(),
                userRequestDTO.name(),
                email,
                passwordEncoder.encode(userRequestDTO.password())
        );

        userRepository.saveAndFlush(user);

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        String hashCode = HashUtils.generateTokenHash(code);

        UserSecurityState userSecurityState = new UserSecurityState(user);

        userSecurityState.startActivationVerification(hashCode, Instant.now(clock));

        securityStateRepository.save(userSecurityState);

        notificationService.sendActivationEmail(email, code);

        return GENERIC_RESPONSE;
    }

    // Activate User Account
    @Transactional(noRollbackFor = InvalidActivationCodeException.class)
    public MessageResponseDTO activateUserAccount(UserActivateAccountDTO dto) {
        String email = dto.email().toString();

        Instant now = Instant.now(clock);

        User user = userRepository.findByEmail(email).orElseThrow(() -> new InvalidActivationCodeException());

        if(user.getStatus() != Status.PENDING_VERIFICATION) {
            throw new InvalidActivationCodeException();
        }

        UserSecurityState securityState = securityStateRepository.findByIdForUpdate(user.getId()).orElseThrow(() -> new InvalidActivationCodeException());

        securityState.assertActivationAccountNotBlocked(now);

        Instant expiresAt = securityState.getActivationCodeExpiresAt();
        String storedHash = securityState.getActivationCodeHash();

        if (expiresAt == null || storedHash == null || now.isAfter(expiresAt)) {
            throw new InvalidActivationCodeException();
        }

        String providedCodeInHash = HashUtils.generateTokenHash(dto.code());

        if(storedHash == null || !MessageDigest.isEqual(
                        providedCodeInHash.getBytes(StandardCharsets.UTF_8),
                        storedHash.getBytes(StandardCharsets.UTF_8)
                        )) {
            securityState.registerActivationAccountFailure(now);
            throw new InvalidActivationCodeException();
        }

        user.activate();
        securityState.clearActivationUserAccount();

        return new MessageResponseDTO("Account activated successfully.");
    }

    // Resend Activate Code
    @Transactional
    public MessageResponseDTO resendActivateCode(EmailRequestDTO requestDTO) {
        String email = requestDTO.email().toLowerCase();
        Instant now = Instant.now(clock);

        String generatedCode = String.format("%06d", RANDOM.nextInt(1_000_000));
        String codeHash = HashUtils.generateTokenHash(generatedCode);

        userRepository.findByEmail(email)
                .filter(User::canResendActivationCode)
                .flatMap(u -> securityStateRepository.findByUserEmailForUpdate(email))
                .filter(state -> state.canResendVerification(now))
                .ifPresent(state -> {
                    state.startActivationVerification(codeHash, now);
                    securityStateRepository.save(state);

                    notificationService.resendActivationCode(email, generatedCode);
                });

        return new MessageResponseDTO("If the account is pending activation you'll receive an email with a new code.");
    }

    // Get current user profile
    @Transactional(readOnly = true)
    public UserResponseDTO getCurrentUserProfile(UUID userId) {
        User user = findUserOrElseThrow(userId);
        return UserResponseDTO.from(user);
    }

    // Update User Profile
    @Transactional
    public UserResponseDTO updateUserProfile(UserUpdateDTO requestDTO, UUID userId) {
        User user = findUserOrElseThrow(userId);

        user.setName(requestDTO.name());
        User userUpdate = userRepository.save(user);
        return UserResponseDTO.from(userUpdate);
    }

    // Change password
    @Transactional
    public void changePassword(UserChangePasswordDTO requestDTO, UUID userId) {
        User user = findUserOrElseThrow(userId);

        // (rawpassword, encodedPassword)
        if(!passwordEncoder.matches(requestDTO.currentPassword(), user.getPasswordHash())) {
            throw new InvalidCurrentPasswordException();
        }

        if(passwordEncoder.matches(requestDTO.newPassword(), user.getPasswordHash())) {
            throw new SamePasswordException();
        }

        String newPasswordEncoded = passwordEncoder.encode(requestDTO.newPassword());
        user.changePasswordHash(newPasswordEncoded);
    }

    // Change Email Request
    @Transactional(noRollbackFor = InvalidCurrentPasswordException.class)
    public MessageResponseDTO changeEmail(UserChangeEmailDTO requestDTO, UUID userId) {
        Instant now = Instant.now(clock);
        String newEmail = requestDTO.newEmail();

        User user = findUserOrElseThrow(userId);
        UserSecurityState userSecurityState = securityStateRepository.findByIdForUpdate(user.getId())
                .orElseThrow(this::securityStateNotFound);

        userSecurityState.assertChangeEmailNotBlocked(now);

        if (!passwordEncoder.matches(requestDTO.currentPassword(), user.getPasswordHash())) {
            userSecurityState.registerChangeEmailRequestFailure(now);
            throw new InvalidCurrentPasswordException();
        }

        if(newEmail.equals(user.getEmail())) {
            throw new SameEmailException();
        }

        if(userRepository.existsByEmail(newEmail)) {
            throw new EmailAlreadyInUseException();
        }

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        String hashConfirmCode = HashUtils.generateTokenHash(code);

        userSecurityState.startEmailChange(
                newEmail,
                hashConfirmCode,
                now.plus(CHANGE_EMAIL_VERIFICATION_CODE_EXPIRES_IN_MINUTES, ChronoUnit.MINUTES)
        );
        userSecurityState.registerChangeEmailRequestSuccess(now);

        notificationService.sendCodeEmailChange(newEmail, code);

        return new MessageResponseDTO("A code is sent to your email to confirm email change. The current email is only replaced after the code is confirmed.");
    }

    // Confirm email change
    @Transactional(noRollbackFor = InvalidCodeEmailChangeException.class)
    public MessageResponseDTO confirmChangeEmail(VerificationCodeEmailChangeDTO requestDTO, UUID userId) {
        Instant now = Instant.now(clock);

        User user = findUserOrElseThrow(userId);
        UserSecurityState userSecurityState = securityStateRepository.findByIdForUpdate(userId)
                .orElseThrow(this::securityStateNotFound);

        userSecurityState.assertChangeEmailConfirmNotBlocked(now);

        Instant expiresAt = userSecurityState.getEmailChangeCodeExpiresAt();

        if (!userSecurityState.hasPendingEmailChange()) {
            throw new NoPendingEmailChangeException();
        }

        if(now.isAfter(expiresAt)) {
            throw new ExpiredCodeException();
        }

        String confirmCode = HashUtils.generateTokenHash(requestDTO.code());

        String storedHash = userSecurityState.getEmailChangeCodeHash();

        if(storedHash == null || !MessageDigest.isEqual(
                confirmCode.getBytes(StandardCharsets.UTF_8),
                storedHash.getBytes(StandardCharsets.UTF_8)
        )) {
            userSecurityState.registerChangeEmailConfirmFailure(now);
            throw new InvalidCodeEmailChangeException();
        }

        String pendingEmail = userSecurityState.getEmailChangePendingEmail();

        if(userRepository.existsByEmail(pendingEmail)) {
            throw new EmailAlreadyInUseException();
        }

        String oldEmail = user.getEmail();

        try{
            user.changeEmail(pendingEmail);
            userRepository.flush();
        } catch (DataIntegrityViolationException e) {
            if(isEmailUniqueViolation(e)) {
                throw new EmailAlreadyInUseException();
            } throw e;
        }

        userSecurityState.clearPendingEmailChange();

        notificationService.sendEmailChangeAlert(oldEmail);

        return new MessageResponseDTO("Email changed successfully.");
    }

    // Deactivate User
    @Transactional
    public void deactivateUser(UUID userId) {
        User user = userRepository.findByIdForUpdate(userId).orElseThrow(() -> new ResourceNotFoundException("User not found.", "User not found"));

        List<Account> activeAccounts =
                accountRepository.findByUserIdAndStatusForUpdate(userId, AccountStatus.ACTIVE);

        if(activeAccounts.stream().anyMatch(a -> a.getBalance().signum() != 0)) {
            throw new ActiveAccountWithBalanceException();
        }

        activeAccounts.forEach(Account::closeAccount);
        user.deactivate();
    }

    // Private methods - Utils
    private ResourceNotFoundException securityStateNotFound() {
        return new ResourceNotFoundException("User Security State Not Found.", "User Security State Not Found.");
    }

    private ResourceNotFoundException userNotFound() {
        return new ResourceNotFoundException("User Not Found.", "User Not Found.");
    }

    private User findUserOrElseThrow(UUID userId) {
        return userRepository.findById(userId).orElseThrow(this::userNotFound);
    }

    private boolean notifyIfDuplicate(UserRequestDTO dto, String email) {
        if (userRepository.existsByEmail(email)) {
            notificationService.sendDuplicateRegistrationAlert(email);
            return true;
        }

        return userRepository.findByCpf(dto.cpf())
                .map(existing -> {
                    notificationService.sendDuplicateRegistrationAlert(existing.getEmail());
                    return true;
                }).orElse(false);
    }

    @Transactional(readOnly = true)
    public void handleDuplicateRegistration(UserRequestDTO dto) {
        notifyIfDuplicate(dto, dto.email().toLowerCase(Locale.ROOT));
    }

    private boolean isEmailUniqueViolation(DataIntegrityViolationException e) {
        Throwable cause = e.getCause();
        return cause instanceof org.hibernate.exception.ConstraintViolationException cve
                && "users_email_key".equals(cve.getConstraintName());
    }
}
