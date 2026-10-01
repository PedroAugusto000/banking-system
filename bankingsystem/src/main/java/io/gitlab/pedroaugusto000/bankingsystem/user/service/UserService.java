package io.gitlab.pedroaugusto000.bankingsystem.user.service;

import io.gitlab.pedroaugusto000.bankingsystem.application.dto.MessageResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.user.dto.UserRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.User;
import io.gitlab.pedroaugusto000.bankingsystem.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Create user
    public MessageResponseDTO create(UserRequestDTO userRequestDTO) {
        Optional<User> existing = userRepository.findByCpfOrEmail(userRequestDTO.cpf(), userRequestDTO.email());

        if (existing.isPresent()) {
            notificationService.sendDuplicateRegistrationAlert(existing.get().getEmail());
            return GENERIC_RESPONSE;
        }
        User user = new User(
                userRequestDTO.cpf(),
                userRequestDTO.name(),
                userRequestDTO.email(),
                passwordEncoder.encode(userRequestDTO.password())
        );

        userRepository.save(user);
        notificationService.sendActivationEmail(user.getEmail());

        return GENERIC_RESPONSE;
    }
}
