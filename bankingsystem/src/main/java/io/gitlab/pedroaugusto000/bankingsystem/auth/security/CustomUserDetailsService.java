package io.gitlab.pedroaugusto000.bankingsystem.auth.security;

import io.gitlab.pedroaugusto000.bankingsystem.user.model.User;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.UserSecurityState;
import io.gitlab.pedroaugusto000.bankingsystem.user.repository.SecurityStateRepository;
import io.gitlab.pedroaugusto000.bankingsystem.user.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final SecurityStateRepository securityStateRepository;

    public CustomUserDetailsService(UserRepository userRepository, SecurityStateRepository securityStateRepository) {
        this.userRepository = userRepository;
        this.securityStateRepository = securityStateRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String cpf) throws UsernameNotFoundException {
        User user = userRepository.findByCpf(cpf).orElseThrow(() -> new UsernameNotFoundException("Invalid credentials."));
        return buildUserDetails(user);
    }

    public CustomUserDetails loadUserById(UUID userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new UsernameNotFoundException("Invalid credentials."));
        return buildUserDetails(user);
    }

    private CustomUserDetails buildUserDetails(User user) {

        Instant lockedUntil = securityStateRepository.findById(user.getId())
                .map(UserSecurityState::getLockedUntil)
                .orElse(null);

        return new CustomUserDetails(
                user.getId(),
                user.getCpf(),
                user.getPasswordHash(),
                user.getStatus(),
                lockedUntil,
                user.getTokenVersion()
        );
    }
}
