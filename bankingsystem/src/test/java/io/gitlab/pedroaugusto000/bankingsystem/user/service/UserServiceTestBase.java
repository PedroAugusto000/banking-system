package io.gitlab.pedroaugusto000.bankingsystem.user.service;

import io.gitlab.pedroaugusto000.bankingsystem.account.repository.AccountRepository;
import io.gitlab.pedroaugusto000.bankingsystem.application.notification.NotificationService;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.User;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.UserSecurityState;
import io.gitlab.pedroaugusto000.bankingsystem.user.repository.SecurityStateRepository;
import io.gitlab.pedroaugusto000.bankingsystem.user.repository.UserRepository;
import io.gitlab.pedroaugusto000.bankingsystem.user.service.UserService;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
abstract class UserServiceTestBase {

    @Mock protected UserRepository userRepository;
    @Mock protected PasswordEncoder passwordEncoder;
    @Mock protected NotificationService notificationService;
    @Mock protected SecurityStateRepository securityStateRepository;
    @Mock protected AccountRepository accountRepository;

    @InjectMocks
    protected UserService userService;

    @Spy
    protected Clock clock = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC);

    protected static final String CPF = "12345678900";
    protected static final String NAME = "Pedro";
    protected static final String EMAIL = "pedro@email.com";
    protected static final String RAW_PASSWORD = "password123";
    protected static final String ENCODED_PASSWORD = "encoded-password";

    protected User newUser() {
        User user = new User(CPF, NAME, EMAIL, ENCODED_PASSWORD);
        UUID userId = UUID.randomUUID();
        ReflectionTestUtils.setField(user, "id", userId);
        return user;
    }

    protected UserSecurityState newUserState(User user) {
        UserSecurityState userState = new UserSecurityState(user);
        ReflectionTestUtils.setField(userState, "userId", user.getId());
        return userState;
    }
}
