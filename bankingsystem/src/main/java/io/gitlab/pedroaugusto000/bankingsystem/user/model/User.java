package io.gitlab.pedroaugusto000.bankingsystem.user.model;

import io.gitlab.pedroaugusto000.bankingsystem.user.model.enums.Status;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(length = 11, nullable = false, unique = true)
    private String cpf;

    @Column(length = 100, nullable = false)
    private String name;

    @Column(length = 100, nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", length = 100, nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private Status status;

    @CreatedDate
    @Column(name = "created_at")
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "token_version", nullable = false)
    private int tokenVersion = 0;

    protected User() {}

    // Question to generate constructor: "What this object need to born valid?"
    public User(String cpf, String name, String email, String passwordHash) {
        this.cpf = cpf;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.status = Status.PENDING_VERIFICATION;
    }

    // Getters

    public UUID getId() {
        return id;
    }

    public String getCpf() {
        return cpf;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public Status getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Integer getTokenVersion() {
        return tokenVersion;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    // Setters

    public void setName(String name) {
        this.name = name;
    }

   // Domain Methods

    // Activate user account
    public void activate() {
        this.status = Status.ACTIVE;
    }

    // Deactivate user account
    public void deactivate() {
        this.status = Status.INACTIVE;
        invalidateSessions();
    }

    // Invalidate User Session
    public void invalidateSessions() {
            this.tokenVersion++;
    }

    // Set the new email and invalidate session
    public void changeEmail(String newEmail) {
        if (newEmail == null || newEmail.isBlank()) {
            throw new IllegalArgumentException("Email must not be blank.");
        }

        this.email = newEmail;
        invalidateSessions();
    }

    // Change password and invalidate session
    public void changePasswordHash(String newPasswordHash) {
        if (newPasswordHash == null || newPasswordHash.isBlank()) {
            throw new IllegalArgumentException("Password hash must not be blank.");
        }
        this.passwordHash = newPasswordHash;
        invalidateSessions();
    }

    // Assert if the user can receive activation token
    public boolean canResendActivationCode() {
        return this.status == Status.PENDING_VERIFICATION;
    }
}
