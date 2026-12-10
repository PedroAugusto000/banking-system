package io.gitlab.pedroaugusto000.bankingsystem.user.model;

import io.gitlab.pedroaugusto000.bankingsystem.common.model.AttemptLimiter;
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
@Table(name = "user_security_states")
@EntityListeners(AuditingEntityListener.class)
public class UserSecurityState {

    // ===== Policies =====
    private static final Duration ACTIVATION_CODE_TTL = Duration.ofMinutes(15);
    private static final Duration ACTIVATION_RESEND_COOLDOWN = Duration.ofSeconds(60);
    private static final int ACTIVATION_MAX_ATTEMPTS = 5;
    private static final Duration ACTIVATION_LOCKOUT = Duration.ofSeconds(60);

    private static final int EMAIL_REQUEST_MAX_ATTEMPTS = 5;
    private static final Duration EMAIL_REQUEST_LOCKOUT = Duration.ofMinutes(5);
    private static final Duration EMAIL_REQUEST_SUCCESS_COOLDOWN = Duration.ofMinutes(3);

    private static final int EMAIL_CONFIRM_MAX_ATTEMPTS = 5;
    private static final Duration EMAIL_CONFIRM_LOCKOUT = Duration.ofMinutes(5);

    // ===== Identity =====
    @Id
    @Column(name = "user_id")
    private UUID userId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // ===== Login =====
    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "attempts", column = @Column(name = "login_failed_attempts", nullable = false)),
            @AttributeOverride(name = "blockedUntil", column = @Column(name = "login_blocked_until"))
    })
    private AttemptLimiter loginLimiter = new AttemptLimiter();

    // ===== User account activation =====
    @Column(name = "activation_code_hash", length = 100)
    private String activationCodeHash;

    @Column(name = "activation_code_expires_at")
    private Instant activationCodeExpiresAt;

    @Column(name = "activation_resend_available_at")
    private Instant activationResendAvailableAt;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "attempts", column = @Column(name = "activation_failed_attempts", nullable = false)),
            @AttributeOverride(name = "blockedUntil", column = @Column(name = "activation_blocked_until"))
    })
    private AttemptLimiter activationLimiter = new AttemptLimiter();

    // ===== Email exchange =====
    @Column(name = "email_change_pending_email", length = 100)
    private String emailChangePendingEmail;

    @Column(name = "email_change_code_hash", length = 100)
    private String emailChangeCodeHash;

    @Column(name = "email_change_code_expires_at")
    private Instant emailChangeCodeExpiresAt;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "attempts", column = @Column(name = "email_change_request_failed_attempts", nullable = false)),
            @AttributeOverride(name = "blockedUntil", column = @Column(name = "email_change_request_blocked_until"))
    })
    private AttemptLimiter emailRequestLimiter = new AttemptLimiter();

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "attempts", column = @Column(name = "email_change_confirm_failed_attempts", nullable = false)),
            @AttributeOverride(name = "blockedUntil", column = @Column(name = "email_change_confirm_blocked_until"))
    })
    private AttemptLimiter emailConfirmLimiter = new AttemptLimiter();

    // ===== Constructor =====
    protected UserSecurityState() {}

    public UserSecurityState(User user) {
        this.user = user;
    }

    // ===== Login =====
    public void incrementFailedAttempts() { loginLimiter.incrementAttempts(); }

    public void lockUntil(Instant until) { loginLimiter.blockUntil(until); }

    public void resetFailedAttempts() { loginLimiter.reset(); }

    public boolean isLocked(Instant now) { return loginLimiter.isBlocked(now); }

    public boolean hasExpiredLock(Instant now) {
        return loginLimiter.getBlockedUntil() != null && !loginLimiter.isBlocked(now);
    }

    // ===== User account activation =====
    public void startActivationVerification(String codeHash, Instant now) {
        this.activationCodeHash = codeHash;
        this.activationCodeExpiresAt = now.plus(ACTIVATION_CODE_TTL);
        this.activationResendAvailableAt = now.plus(ACTIVATION_RESEND_COOLDOWN);
        activationLimiter.resetAttempts();
    }

    public void assertActivationAccountNotBlocked(Instant now) {
        if (activationLimiter.isBlocked(now)) {
            throw new ActivationAccountCooldownException();
        }
    }

    public void registerActivationAccountFailure(Instant now) {
        activationLimiter.registerFailure(now, ACTIVATION_MAX_ATTEMPTS, ACTIVATION_LOCKOUT);
        if (activationLimiter.isBlocked(now)) {
            this.activationCodeHash = null; // invalidates the code when blocked
        }
    }

    public void clearActivationUserAccount() {
        activationLimiter.reset();
        this.activationCodeHash = null;
        this.activationCodeExpiresAt = null;
    }

    public boolean canResendVerification(Instant now) {
        return activationResendAvailableAt == null || !now.isBefore(activationResendAvailableAt);
    }

    // ===== Email exchange: request =====
    public void assertChangeEmailNotBlocked(Instant now) {
        if (emailRequestLimiter.isBlocked(now)) {
            throw new ChangeEmailBlockedException(emailRequestLimiter.getBlockedUntil());
        }
    }

    public void registerChangeEmailRequestFailure(Instant now) {
        emailRequestLimiter.registerFailure(now, EMAIL_REQUEST_MAX_ATTEMPTS, EMAIL_REQUEST_LOCKOUT);
    }

    public void registerChangeEmailRequestSuccess(Instant now) {
        emailRequestLimiter.resetAttempts();
        emailRequestLimiter.blockUntil(now.plus(EMAIL_REQUEST_SUCCESS_COOLDOWN));
    }

    public void startEmailChange(String newEmail, String codeHash, Instant expiresAt) {
        this.emailChangePendingEmail = newEmail;
        this.emailChangeCodeHash = codeHash;
        this.emailChangeCodeExpiresAt = expiresAt;
        emailConfirmLimiter.resetAttempts();
    }

    // ===== Email exchange: confirmation =====
    public void assertChangeEmailConfirmNotBlocked(Instant now) {
        if (emailConfirmLimiter.isBlocked(now)) {
            throw new ChangeEmailConfirmBlockedException(emailConfirmLimiter.getBlockedUntil());
        }
    }

    public void registerChangeEmailConfirmFailure(Instant now) {
        emailConfirmLimiter.registerFailure(now, EMAIL_CONFIRM_MAX_ATTEMPTS, EMAIL_CONFIRM_LOCKOUT);
    }

    public void clearPendingEmailChange() {
        this.emailChangePendingEmail = null;
        this.emailChangeCodeHash = null;
        this.emailChangeCodeExpiresAt = null;
        emailConfirmLimiter.reset();
    }

    public boolean hasPendingEmailChange() {
        return emailChangePendingEmail != null && emailChangeCodeExpiresAt != null;
    }

    // ===== Getters =====
    public UUID getUserId() { return userId; }
    public User getUser() { return user; }

    public Instant getLockedUntil() { return loginLimiter.getBlockedUntil(); }
    public int getFailedLoginAttempts() { return loginLimiter.getAttempts(); }

    public String getActivationCodeHash() { return activationCodeHash; }
    public Instant getActivationCodeExpiresAt() { return activationCodeExpiresAt; }

    public String getEmailChangePendingEmail() { return emailChangePendingEmail; }
    public String getEmailChangeCodeHash() { return emailChangeCodeHash; }
    public Instant getEmailChangeCodeExpiresAt() { return emailChangeCodeExpiresAt; }

    public int getEmailRequestLimiterAttempts() {
        return emailRequestLimiter.getAttempts();
    }

    public int getEmailConfirmLimiterAttempts() {
        return emailConfirmLimiter.getAttempts();
    }
}