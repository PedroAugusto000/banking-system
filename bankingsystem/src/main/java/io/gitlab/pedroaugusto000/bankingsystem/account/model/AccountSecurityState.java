package io.gitlab.pedroaugusto000.bankingsystem.account.model;

import io.gitlab.pedroaugusto000.bankingsystem.account.exception.ClosureAccountBlockedException;
import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "account_security_state")
@EntityListeners(AuditingEntityListener.class)
public class AccountSecurityState {

    @Id
    @Column(name = "account_id")
    private UUID accountId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id")
    private Account account;

    @Column(name = "code_hash_closure_request", length = 100)
    private String codeHashClosureRequest;

    @Column(name = "code_closure_request_expires_at")
    private Instant codeClosureRequestExpiresAt;

    @Column(name = "closure_confirm_attempts")
    private int closureConfirmAttempts = 0;

    @Column(name = "closure_request_blocked_until")
    private Instant closureRequestBlockedUntil;

    @Column(name = "closure_confirm_blocked_until")
    private Instant closureConfirmBlockedUntil;

    @CreatedDate
    @Column(name = "created_at")
    private Instant createdAt;

    // Constructors
    protected AccountSecurityState() {}

    public AccountSecurityState(Account account) {
        this.account = account;
    }

    // Getters
    public String getCodeHashClosureRequest() {
        return codeHashClosureRequest;
    }

    public Instant getCodeClosureRequestExpiresAt() {
        return codeClosureRequestExpiresAt;
    }

    // Domain Methods
    // === Closure Request ===
    private static final Duration CODE_CLOSURE_EXPIRES_AT_MINUTES = Duration.ofMinutes(5);

    private static final int CLOSURE_CONFIRM_MAX_ATTEMPTS = 5;
    private static final Duration CLOSURE_CONFIRM_LOCKOUT = Duration.ofMinutes(3);
    private static final Duration CLOSURE_REQUEST_COOLDOWN = Duration.ofMinutes(2);

    public void startClosureRequest(String codeHash, Instant now) {
        this.codeHashClosureRequest = codeHash;
        this.codeClosureRequestExpiresAt = now.plus(CODE_CLOSURE_EXPIRES_AT_MINUTES);
        this.closureConfirmAttempts = 0;
    }

    public void assertClosureRequestNotBlock(Instant now) {
        if(closureRequestBlockedUntil != null && now.isBefore(closureRequestBlockedUntil)) {
            throw new ClosureAccountBlockedException(closureRequestBlockedUntil);
        }
    }

    public void assertClosureConfirmNotBlock(Instant now) {
        if(closureConfirmBlockedUntil != null && now.isBefore(closureConfirmBlockedUntil)) {
            throw new ClosureAccountBlockedException(closureConfirmBlockedUntil);
        }
    }

    public void registerClosureConfirmFailure(Instant now) {
        this.closureConfirmAttempts++;
        if(closureConfirmAttempts >= CLOSURE_CONFIRM_MAX_ATTEMPTS) {
            closureConfirmBlockedUntil = now.plus(CLOSURE_CONFIRM_LOCKOUT);
            closureConfirmAttempts = 0;
        }
    }

    public void closureRequestCooldown(Instant now) {
        this.closureRequestBlockedUntil = now.plus(CLOSURE_REQUEST_COOLDOWN);
    }

    public void clearClosureCode() {
        this.codeHashClosureRequest = null;
        this.codeClosureRequestExpiresAt = null;
    }

    public void resetClosureRequest() {
        clearClosureCode();
        this.closureConfirmAttempts = 0;
        this.closureRequestBlockedUntil = null;
        this.closureConfirmBlockedUntil = null;
    }
}
