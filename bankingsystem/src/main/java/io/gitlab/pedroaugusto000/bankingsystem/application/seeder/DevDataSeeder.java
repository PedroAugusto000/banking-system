package io.gitlab.pedroaugusto000.bankingsystem.application.seeder;

import io.gitlab.pedroaugusto000.bankingsystem.user.model.User;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.UserSecurityState;
import io.gitlab.pedroaugusto000.bankingsystem.user.repository.SecurityStateRepository;
import io.gitlab.pedroaugusto000.bankingsystem.user.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("dev")
public class DevDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final SecurityStateRepository securityStateRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDataSeeder(UserRepository userRepository, SecurityStateRepository securityStateRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.securityStateRepository = securityStateRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.existsByCpf("00000000001")) return;

        User user = new User(
            "00000000001",
            "User Test",
            "usertest@gmail.com",
            passwordEncoder.encode("1411")
        );
        user.activate();

        User user2 = new User(
                "00000000002",
                "User Test 2",
                "usertest2@gmail.com",
                passwordEncoder.encode("1411")
        );
        user2.activate();

        userRepository.save(user);
        userRepository.save(user2);

        securityStateRepository.save(new UserSecurityState(user));
        securityStateRepository.save(new UserSecurityState(user2));
    }
}
