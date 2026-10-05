package io.gitlab.pedroaugusto000.bankingsystem.user.model;

import jakarta.persistence.*;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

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

    // User change email
    @Column(name = "change_email_verification_code_hash", length = 100)
    private String changeEmailVerificationCodeHash;

    @Column(name = "pending_email_change", length = 100)
    private String pendingEmailChange;

    @Column(name = "change_email_verification_code_expires_at")
    private Instant changeEmailVerificationCodeExpiresAt;

    protected UserSecurityState() {}

    public UserSecurityState(User user) {
        this.user = user;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }

    public void setLockedUntil(Instant lockedUntil) {
        this.lockedUntil = lockedUntil;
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

    public void setFailedLoginAttempts(int failedLoginAttempts) {
        this.failedLoginAttempts = failedLoginAttempts;
    }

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

    public void setVerificationCodeHash(String verificationCodeHash) {
        this.verificationCodeHash = verificationCodeHash;
    }

    public void setVerificationCodeExpiresAt(Instant verificationCodeExpiresAt) {
        this.verificationCodeExpiresAt = verificationCodeExpiresAt;
    }

    public void setVerificationResendAvailableAt(Instant verificationResendAvailableAt) {
        this.verificationResendAvailableAt = verificationResendAvailableAt;
    }

    public void setChangeEmailVerificationCodeHash(String changeEmailVerificationCodeHash) {
        this.changeEmailVerificationCodeHash = changeEmailVerificationCodeHash;
    }

    public String getChangeEmailVerificationCodeHash() {
        return changeEmailVerificationCodeHash;
    }

    public String getPendingEmailChange() {
        return pendingEmailChange;
    }

    public void setPendingEmailChange(String pendingEmailChange) {
        this.pendingEmailChange = pendingEmailChange;
    }

    public Instant getChangeEmailVerificationCodeExpiresAt() {
        return changeEmailVerificationCodeExpiresAt;
    }

    public void setChangeEmailVerificationCodeExpiresAt(Instant changeEmailVerificationCodeExpiresAt) {
        this.changeEmailVerificationCodeExpiresAt = changeEmailVerificationCodeExpiresAt;
    }
}
