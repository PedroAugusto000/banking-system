package io.gitlab.pedroaugusto000.bankingsystem.auth.security;

import io.gitlab.pedroaugusto000.bankingsystem.user.model.enums.Status;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class CustomUserDetails implements UserDetails {

    private UUID id;
    private String cpf;
    private String passwordHash;
    private Status status;
    private final Instant lockedUntil;
    private final int tokenVersion;

    public CustomUserDetails(UUID id, String cpf, String passwordHash,
                             Status status, Instant lockedUntil, int tokenVersion) {
        this.id = id;
        this.cpf = cpf;
        this.passwordHash = passwordHash;
        this.status = status;
        this.lockedUntil = lockedUntil;
        this.tokenVersion = tokenVersion;
    }

    public UUID getId() {
        return id;
    }

    public int getTokenVersion() {
        return tokenVersion;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_USER"));
    }

    @Override
    public @Nullable String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return cpf;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return lockedUntil == null || lockedUntil.isBefore(Instant.now());
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return status == Status.ACTIVE;
    }
}
