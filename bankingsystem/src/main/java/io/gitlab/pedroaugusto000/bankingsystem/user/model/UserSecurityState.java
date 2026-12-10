package io.gitlab.pedroaugusto000.bankingsystem.user.model;

import io.gitlab.pedroaugusto000.bankingsystem.user.exception.ActivationAccountCooldownException;
import io.gitlab.pedroaugusto000.bankingsystem.user.exception.ChangeEmailBlockedException;
import io.gitlab.pedroaugusto000.bankingsystem.user.exception.ChangeEmailConfirmBlockedException;
import jakarta.persistence.*;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_security_state")
@EntityListeners(AuditingEntityListener.class)
public class UserSecurityState {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts = 0;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @LastModifiedDate
    @Column(name = "updated_at")
    private Instant updatedAt;

    // User register
    @Column(name = "verification_code_hash", length = 100)
    private String verificationCodeHash;

    @Column(name = "verification_code_expires_at")
    private Instant verificationCodeExpiresAt;

    @Column(name = "verification_resend_available_at")
    private Instant verificationResendAvailableAt;

    // Activation Account
    @Column(name = "failed_activation_account_attempts", nullable = false)
    private int failedActivationAccountAttempts = 0;

    @Column(name = "activation_account_blocked_until")
    private Instant activationAccountBlockedUntil;

    // User change email
    @Column(name = "change_email_verification_code_hash", length = 100)
    private String changeEmailVerificationCodeHash;

    @Column(name = "pending_email_change", length = 100)
    private String pendingEmailChange;

    @Column(name = "change_email_verification_code_expires_at")
    private Instant changeEmailVerificationCodeExpiresAt;

    @Column(name = "change_email_request_attempts", nullable = false)
    private int changeEmailRequestAttempts = 0;

    @Column(name = "change_email_blocked_until")
    private Instant changeEmailBlockedUntil;

    @Column(name = "change_email_confirm_attempts", nullable = false)
    private int changeEmailConfirmAttempts = 0;

    @Column(name = "change_email_confirm_blocked_until")
    private Instant changeEmailConfirmBlockedUntil;

    // Constructors
    protected UserSecurityState() {}

    public UserSecurityState(User user) {
        this.user = user;
    }

    // Getters
    public Instant getLockedUntil() {
        return lockedUntil;
    }

    public UUID getUserId() {
        return userId;
    }

    public User getUser() {
        return user;
    }

    public int getFailedLoginAttempts() {
        return failedLoginAttempts;
    }

    public String getChangeEmailVerificationCodeHash() {
        return changeEmailVerificationCodeHash;
    }

    public String getPendingEmailChange() {
        return pendingEmailChange;
    }

    public Instant getChangeEmailVerificationCodeExpiresAt() {
        return changeEmailVerificationCodeExpiresAt;
    }

    public String getVerificationCodeHash() {
        return verificationCodeHash;
    }

    public Instant getVerificationCodeExpiresAt() {
        return verificationCodeExpiresAt;
    }

    public int getChangeEmailRequestAttempts() {
        return changeEmailRequestAttempts;
    }

    public int getChangeEmailConfirmAttempts() {
        return changeEmailConfirmAttempts;
    }

    public Instant getChangeEmailBlockedUntil() {
        return changeEmailBlockedUntil;
    }

    // Domain methods
    public void incrementFailedAttempts() {
        this.failedLoginAttempts++;
    }

    public void resetFailedAttempts() {
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
    }

    public void lockUntil(Instant lockTime) {
        this.lockedUntil = lockTime;
    }

    public boolean isLocked() {
        return lockedUntil != null && lockedUntil.isAfter(Instant.now());
    }

    public boolean hasExpiredLock() {
        return lockedUntil != null && !lockedUntil.isAfter(Instant.now());
    }

    public boolean hasPendingEmailChange() {
        return pendingEmailChange != null && changeEmailVerificationCodeExpiresAt != null;
    }

    // === Create User ===
    private static final Duration VERIFICATION_CODE_EXPIRES_IN = Duration.ofMinutes(15);
    private static final Duration VERIFICATION_CODE_RESEND_COOLDOWN = Duration.ofSeconds(60);

    public void startActivationVerification(String codeHash, Instant now) {
        this.verificationCodeHash = codeHash;
        this.verificationCodeExpiresAt = now.plus(VERIFICATION_CODE_EXPIRES_IN);
        this.verificationResendAvailableAt = now.plus(VERIFICATION_CODE_RESEND_COOLDOWN);
        this.failedActivationAccountAttempts = 0;
    }

    // === Change Email ===
    // Constants for email change request
    private static final int CHANGE_EMAIL_MAX_ATTEMPTS = 5;
    private static final Duration CHANGE_EMAIL_SUCCESS_COOLDOWN = Duration.ofMinutes(3);
    private static final Duration CHANGE_EMAIL_LOCKOUT = Duration.ofMinutes(5);

    // Constants for email change confirm
    private static final int CHANGE_EMAIL_CONFIRM_MAX_ATTEMPTS = 5;
    private static final Duration CHANGE_EMAIL_CONFIRM_LOCKOUT = Duration.ofMinutes(5);

    public void assertChangeEmailNotBlocked(Instant now) {
        if (changeEmailBlockedUntil != null && now.isBefore(changeEmailBlockedUntil)) {
            throw new ChangeEmailBlockedException(changeEmailBlockedUntil);
        }
    }

    public void registerChangeEmailRequestFailure(Instant now) {
        this.changeEmailRequestAttempts++;
        if (this.changeEmailRequestAttempts >= CHANGE_EMAIL_MAX_ATTEMPTS) {
            this.changeEmailBlockedUntil = now.plus(CHANGE_EMAIL_LOCKOUT);
            this.changeEmailRequestAttempts = 0;
        }
    }

    public void registerChangeEmailRequestSuccess(Instant now) {
        this.changeEmailRequestAttempts = 0;
        this.changeEmailBlockedUntil = now.plus(CHANGE_EMAIL_SUCCESS_COOLDOWN);
    }

    public void startEmailChange(String newEmail, String codeHash, Instant expiresAt) {
        this.pendingEmailChange = newEmail;
        this.changeEmailVerificationCodeHash = codeHash;
        this.changeEmailVerificationCodeExpiresAt = expiresAt;
        this.changeEmailConfirmAttempts = 0;
    }

    public void assertChangeEmailConfirmNotBlocked(Instant now) {
        if (changeEmailConfirmBlockedUntil != null && now.isBefore(changeEmailConfirmBlockedUntil)) {
            throw new ChangeEmailConfirmBlockedException(changeEmailConfirmBlockedUntil);
        }
    }

    public void registerChangeEmailConfirmFailure(Instant now) {
        this.changeEmailConfirmAttempts++;
        if (this.changeEmailConfirmAttempts >= CHANGE_EMAIL_CONFIRM_MAX_ATTEMPTS) {
            this.changeEmailConfirmBlockedUntil = now.plus(CHANGE_EMAIL_CONFIRM_LOCKOUT);
            this.changeEmailConfirmAttempts = 0;
        }
    }

    public void clearPendingEmailChange() {
        this.pendingEmailChange = null;
        this.changeEmailVerificationCodeHash = null;
        this.changeEmailVerificationCodeExpiresAt = null;
        this.changeEmailConfirmAttempts = 0;
        this.changeEmailConfirmBlockedUntil = null;
    }

    // === Activation User Account ===
    private static final int ACTIVATION_ACCOUNT_MAX_ATTEMPTS = 5;
    private static final Duration ACTIVATION_ACCOUNT_COOLDOWN = Duration.ofSeconds(60);

    public void registerActivationAccountFailure(Instant now) {
        this.failedActivationAccountAttempts++;
        if(failedActivationAccountAttempts >= ACTIVATION_ACCOUNT_MAX_ATTEMPTS) {
            this.activationAccountBlockedUntil = now.plus(ACTIVATION_ACCOUNT_COOLDOWN);
            this.verificationCodeHash = null;
            this.failedActivationAccountAttempts = 0;
        }
    }

    public void assertActivationAccountNotBlocked(Instant now) {
        if (activationAccountBlockedUntil != null && now.isBefore(activationAccountBlockedUntil)) {
            throw new ActivationAccountCooldownException();
        }
    }

    public void clearActivationUserAccount() {
        this.failedActivationAccountAttempts = 0;
        this.activationAccountBlockedUntil = null;
        this.verificationCodeHash = null;
        this.verificationCodeExpiresAt = null;
    }
}
