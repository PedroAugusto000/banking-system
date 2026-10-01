package io.gitlab.pedroaugusto000.bankingsystem.auth.exception;

public class UserLockedException extends RuntimeException {

    private final long retryAfterSeconds;
    private final long remainingMinutes;

    public UserLockedException(long retryAfterSeconds, long remainingMinutes) {
        super(String.format("Too many failed login attempts. Please try again in %d minutes.", remainingMinutes));
        this.retryAfterSeconds = retryAfterSeconds;
        this.remainingMinutes = remainingMinutes;
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }

    public long getRemainingMinutes() {
        return remainingMinutes;
    }
}
