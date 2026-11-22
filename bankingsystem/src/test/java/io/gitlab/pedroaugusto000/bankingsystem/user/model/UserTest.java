package io.gitlab.pedroaugusto000.bankingsystem.user.model;

import io.gitlab.pedroaugusto000.bankingsystem.user.model.enums.Status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserTest {

    private User user;

    @BeforeEach
    void setUp() {
        user = new User("12345678901", "Pedro", "pedro@email.com", "hash123");
    }

    @Test
    @DisplayName("Deve nascer PENDING_VERIFICATION com tokenVersion 0")
    void shouldBeBornValid() {
        assertThat(user.getStatus()).isEqualTo(Status.PENDING_VERIFICATION);
        assertThat(user.getTokenVersion()).isZero();
        assertThat(user.getEmail()).isEqualTo("pedro@email.com");
    }

    @Test
    void activate_shouldSetStatusActive() {
        user.activate();

        assertThat(user.getStatus()).isEqualTo(Status.ACTIVE);
    }

    @Test
    void deactivate_shouldSetInactiveAndInvalidateSessions() {
        int before = user.getTokenVersion();

        user.deactivate();

        assertThat(user.getStatus()).isEqualTo(Status.INACTIVE);
        assertThat(user.getTokenVersion()).isEqualTo(before + 1);
    }

    @Test
    void invalidateSessions_shouldIncrementTokenVersion() {
        user.invalidateSessions();
        user.invalidateSessions();

        assertThat(user.getTokenVersion()).isEqualTo(2);
    }

    @Nested
    class ChangeEmail {

        @Test
        void shouldChangeEmailAndInvalidateSessions() {
            user.changeEmail("novo@email.com");

            assertThat(user.getEmail()).isEqualTo("novo@email.com");
            assertThat(user.getTokenVersion()).isEqualTo(1);
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void shouldRejectBlankEmail(String invalid) {
            assertThatThrownBy(() -> user.changeEmail(invalid))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Email must not be blank.");
        }

        @Test
        void shouldNotChangeStateWhenEmailInvalid() {
            assertThatThrownBy(() -> user.changeEmail(" "))
                    .isInstanceOf(IllegalArgumentException.class);

            assertThat(user.getEmail()).isEqualTo("pedro@email.com");
            assertThat(user.getTokenVersion()).isZero();
        }
    }

    @Nested
    class ChangePasswordHash {

        @Test
        void shouldChangeHashAndInvalidateSessions() {
            user.changePasswordHash("newHash");

            assertThat(user.getPasswordHash()).isEqualTo("newHash");
            assertThat(user.getTokenVersion()).isEqualTo(1);
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void shouldRejectBlankHash(String invalid) {
            assertThatThrownBy(() -> user.changePasswordHash(invalid))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Password hash must not be blank.");
        }

        @Test
        void shouldNotChangeStateWhenPasswordInvalid() {
            assertThatThrownBy(() -> user.changePasswordHash("   "))
                    .isInstanceOf(IllegalArgumentException.class);

            assertThat(user.getPasswordHash()).isEqualTo("hash123");
            assertThat(user.getTokenVersion()).isZero();
        }
    }
}