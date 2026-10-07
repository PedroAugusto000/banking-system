package io.gitlab.pedroaugusto000.bankingsystem.account.model;

import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "account_token")
@EntityListeners(AuditingEntityListener.class)
public class AccountToken {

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

    @CreatedDate
    @Column(name = "created_at")
    private Instant createdAt;

    protected AccountToken() {}

    public AccountToken(Account account) {
        this.account = account;
    }

    public void setCodeHashClosureRequest(String codeHashClosureRequest) {
        this.codeHashClosureRequest = codeHashClosureRequest;
    }

    public void setCodeClosureRequestExpiresAt(Instant codeClosureRequestExpiresAt) {
        this.codeClosureRequestExpiresAt = codeClosureRequestExpiresAt;
    }

    public String getCodeHashClosureRequest() {
        return codeHashClosureRequest;
    }

    public Instant getCodeClosureRequestExpiresAt() {
        return codeClosureRequestExpiresAt;
    }
}
