package io.gitlab.pedroaugusto000.bankingsystem.account.model;

import io.gitlab.pedroaugusto000.bankingsystem.account.exception.ClosureAccountBlockedException;
import io.gitlab.pedroaugusto000.bankingsystem.common.model.AttemptLimiter;
import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "account_security_states")
@EntityListeners(AuditingEntityListener.class)
public class AccountSecurityState {

    @Id
    @Column(name = "account_id")
    private UUID accountId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id")
    private Account account;

    @Column(name = "closure_code_hash", length = 100)
    private String closureCodeHash;

    @Column(name = "closure_code_expires_at")
    private Instant closureCodeExpiresAt;

    @Embedded
    @AttributeOverride(name = "attempts", column = @Column(name = "closure_request_failed_attempts"))
    @AttributeOverride(name = "blockedUntil", column = @Column(name = "closure_request_blocked_until"))
    private AttemptLimiter closureRequestLimiter = new AttemptLimiter();

    @Embedded
    @AttributeOverride(name = "attempts", column = @Column(name = "closure_confirm_failed_attempts"))
    @AttributeOverride(name = "blockedUntil", column = @Column(name = "closure_confirm_blocked_until"))
    private AttemptLimiter closureConfirmLimiter = new AttemptLimiter();

    @CreatedDate
    @Column(name = "created_at")
    private Instant createdAt;

    // Constructors
    protected AccountSecurityState() {}

    public AccountSecurityState(Account account) {
        this.account = account;
    }

    // Getters
    public String getClosureCodeHash() {
        return closureCodeHash;
    }

    public Instant getClosureCodeExpiresAt() {
        return closureCodeExpiresAt;
    }

    // Domain Methods
    // === Closure Request ===
    private static final Duration CLOSURE_CODE_TTL = Duration.ofMinutes(5);
    private static final int CLOSURE_CONFIRM_MAX_ATTEMPTS = 5;
    private static final Duration CLOSURE_CONFIRM_LOCKOUT = Duration.ofMinutes(3);
    private static final Duration CLOSURE_REQUEST_COOLDOWN = Duration.ofMinutes(2);

    public void startClosureRequest(String codeHash, Instant now) {
        this.closureCodeHash = codeHash;
        this.closureCodeExpiresAt = now.plus(CLOSURE_CODE_TTL);
        closureConfirmLimiter.resetAttempts();
    }

    public void assertClosureRequestNotBlock(Instant now) {
        if (closureRequestLimiter.isBlocked(now)) {
            throw new ClosureAccountBlockedException(closureRequestLimiter.getBlockedUntil());
        }
    }

    public void assertClosureConfirmNotBlock(Instant now) {
        if (closureConfirmLimiter.isBlocked(now)) {
            throw new ClosureAccountBlockedException(closureConfirmLimiter.getBlockedUntil());
        }
    }

    public void registerClosureConfirmFailure(Instant now) {
        closureConfirmLimiter.registerFailure(now, CLOSURE_CONFIRM_MAX_ATTEMPTS, CLOSURE_CONFIRM_LOCKOUT);
    }

    public void closureRequestCooldown(Instant now) {
        closureRequestLimiter.blockUntil(now.plus(CLOSURE_REQUEST_COOLDOWN));
    }

    public void clearClosureCode() {
        this.closureCodeHash = null;
        this.closureCodeExpiresAt = null;
    }

    public void resetClosureRequest() {
        clearClosureCode();
        closureRequestLimiter.reset();
        closureConfirmLimiter.reset();
    }
}
