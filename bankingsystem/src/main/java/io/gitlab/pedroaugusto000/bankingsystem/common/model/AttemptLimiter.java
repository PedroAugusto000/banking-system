package io.gitlab.pedroaugusto000.bankingsystem.common.model;

import jakarta.persistence.Embeddable;

import java.time.Duration;
import java.time.Instant;

@Embeddable
public class AttemptLimiter {

    private int attempts = 0;
    private Instant blockedUntil;

    public boolean isBlocked(Instant now) {
        return blockedUntil != null && now.isBefore(blockedUntil);
    }

    public void registerFailure(Instant now, int maxAttempts, Duration lockout) {
        attempts++;
        if (attempts >= maxAttempts) {
            blockedUntil = now.plus(lockout);
            attempts = 0;
        }
    }

    public void incrementAttempts() { attempts++; }

    public void blockUntil(Instant until) { blockedUntil = until; }

    public void resetAttempts() { attempts = 0; }

    public void reset() {
        attempts = 0;
        blockedUntil = null;
    }

    public int getAttempts() { return attempts; }

    public Instant getBlockedUntil() { return blockedUntil; }
}
