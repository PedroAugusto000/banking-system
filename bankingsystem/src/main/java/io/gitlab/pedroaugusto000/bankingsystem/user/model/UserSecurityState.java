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

    protected UserSecurityState() {}

    public UserSecurityState(User user) {
        this.user = user;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }
}
