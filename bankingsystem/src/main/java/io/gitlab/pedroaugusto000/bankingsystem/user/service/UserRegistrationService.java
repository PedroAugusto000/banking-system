package io.gitlab.pedroaugusto000.bankingsystem.user.service;

import io.gitlab.pedroaugusto000.bankingsystem.application.dto.MessageResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.application.notification.NotificationService;
import io.gitlab.pedroaugusto000.bankingsystem.user.dto.UserRequestDTO;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class UserRegistrationService {

    private final UserService userService;

    public UserRegistrationService(UserService userService) {
        this.userService = userService;
    }

    public MessageResponseDTO create(UserRequestDTO requestDTO) {
        try {
            return userService.create(requestDTO);
        } catch (DataIntegrityViolationException e) {
            userService.handleDuplicateRegistration(requestDTO);
            return UserService.GENERIC_RESPONSE;
        }
    }
}
