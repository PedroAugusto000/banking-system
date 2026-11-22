package io.gitlab.pedroaugusto000.bankingsystem.user.model;

import io.gitlab.pedroaugusto000.bankingsystem.user.exception.ChangeEmailBlockedException;
import io.gitlab.pedroaugusto000.bankingsystem.user.exception.ChangeEmailConfirmBlockedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.*;

/*
1. incrementFailedAttempts
2. resetFailedAttempts
3. lockUntil
4. isLocked
5. hasExpiredLock
6. hasPendingEmailChange

7. startActivationVerification

8. assertChangeEmailNotBlocked
9. registerChangeEmailRequestFailure
10. registerChangeEmailRequestSuccess
11. startEmailChange
12. assertChangeEmailConfirmNotBlocked
13. registerChangeEmailConfirmFailure
14. clearPendingEmailChange
*/

class UserSecurityStateTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    private UserSecurityState state;

    @BeforeEach
    void setUp() {
        User user = new User("12345678901", "Pedro", "pedro@email.com", "hash");
        state = new UserSecurityState(user);
    }

    @Nested
    class ActivationVerification {

        @Test
        void shouldSetCodeHashAndExpiration() {
            state.startActivationVerification("hash", NOW);
            assertThat(state.getVerificationCodeHash()).isEqualTo("hash");
            assertThat(state.getVerificationCodeExpiresAt())
                    .isEqualTo(NOW.plus(Duration.ofMinutes(15)));
        }
    }

    @Nested
    class ChangeEmailRequest {

        @Test
        void shouldNotThrowWhenNeverBlocked() {
            assertThatCode(() -> state.assertChangeEmailNotBlocked(NOW))
                    .doesNotThrowAnyException();
        }

        @Test
        void shouldBlockAndResetCounterOnMaxAttempts() {
            for (int i = 0; i < 5; i++) {
                state.registerChangeEmailRequestFailure(NOW);
            }

            assertThat(state.getChangeEmailBlockedUntil()).isEqualTo(NOW.plus(Duration.ofMinutes(5)));
            assertThat(state.getChangeEmailRequestAttempts()).isZero();
            assertThatThrownBy(() -> state.assertChangeEmailNotBlocked(NOW))
                    .isInstanceOf(ChangeEmailBlockedException.class);
        }

        @Test
        void shouldUnblockAfterLockoutExpires() {
            for (int i = 0; i < 5; i++) {
                state.registerChangeEmailRequestFailure(NOW);
            }

            Instant afterLockout = NOW.plus(Duration.ofMinutes(5));

            assertThatCode(() -> state.assertChangeEmailNotBlocked(afterLockout))
                    .doesNotThrowAnyException();
        }

        @Test
        void success_shouldResetAttemptsAndApplyCooldown() {

            state.registerChangeEmailRequestSuccess(NOW);

            assertThat(state.getChangeEmailRequestAttempts()).isZero();

            assertThatThrownBy(() -> state.assertChangeEmailNotBlocked(NOW.plusSeconds(60)))
                    .isInstanceOf(ChangeEmailBlockedException.class);

            assertThatCode(() -> state.assertChangeEmailNotBlocked(NOW.plus(Duration.ofMinutes(3))))
                    .doesNotThrowAnyException();
        }
    }

    @Nested
    class ChangeEmailConfirm {

        @Test
        void shouldBlockAndResetCounterOnMaxFailures() {
            for (int i = 0; i < 5; i++) {
                state.registerChangeEmailConfirmFailure(NOW);
            }

            assertThat(state.getChangeEmailConfirmAttempts()).isZero();
            assertThatThrownBy(() -> state.assertChangeEmailConfirmNotBlocked(NOW))
                    .isInstanceOf(ChangeEmailConfirmBlockedException.class);
        }

        @Test
        void shouldNotBlockBeforeMaxFailures() {
            for (int i = 0; i < 4; i++) {
                state.registerChangeEmailConfirmFailure(NOW);
            }

            assertThatCode(() -> state.assertChangeEmailConfirmNotBlocked(NOW))
                    .doesNotThrowAnyException();
        }
    }

    @Nested
    class PendingEmailChange {

        @Test
        void start_shouldStoreDataAndResetConfirmAttempts() {
            state.registerChangeEmailConfirmFailure(NOW);
            Instant expires = NOW.plusSeconds(900);

            state.startEmailChange("novo@email.com", "codeHash", expires);

            assertThat(state.getPendingEmailChange()).isEqualTo("novo@email.com");
            assertThat(state.getChangeEmailVerificationCodeHash()).isEqualTo("codeHash");
            assertThat(state.getChangeEmailVerificationCodeExpiresAt()).isEqualTo(expires);
            assertThat(state.getChangeEmailConfirmAttempts()).isZero();
            assertThat(state.hasPendingEmailChange()).isTrue();
        }

        @Test
        void hasPendingEmailChange_shouldBeFalseInitially() {
            assertThat(state.hasPendingEmailChange()).isFalse();
        }

        @Test
        void clear_shouldWipeEverything() {
            state.startEmailChange("novo@email.com", "codeHash", NOW.plusSeconds(900));

            state.clearPendingEmailChange();

            assertThat(state.hasPendingEmailChange()).isFalse();
            assertThat(state.getPendingEmailChange()).isNull();
            assertThat(state.getChangeEmailVerificationCodeHash()).isNull();
            assertThatCode(() -> state.assertChangeEmailConfirmNotBlocked(NOW))
                    .doesNotThrowAnyException();
        }
    }

    @Nested
    class Login {

        @Test
        void incrementAndReset() {
            state.incrementFailedAttempts();
            state.incrementFailedAttempts();
            assertThat(state.getFailedLoginAttempts()).isEqualTo(2);

            state.lockUntil(Instant.now().plusSeconds(60));
            state.resetFailedAttempts();

            assertThat(state.getFailedLoginAttempts()).isZero();
            assertThat(state.getLockedUntil()).isNull();
        }

        @Test
        void isLocked_shouldBeTrueWhenLockInFuture() {
            state.lockUntil(Instant.now().plusSeconds(60));

            assertThat(state.isLocked()).isTrue();
            assertThat(state.hasExpiredLock()).isFalse();
        }

        @Test
        void hasExpiredLock_shouldBeTrueWhenLockInPast() {
            state.lockUntil(Instant.now().minusSeconds(60));

            assertThat(state.isLocked()).isFalse();
            assertThat(state.hasExpiredLock()).isTrue();
        }
    }
}