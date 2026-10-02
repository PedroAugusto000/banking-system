package io.gitlab.pedroaugusto000.bankingsystem.user.controller;

import io.gitlab.pedroaugusto000.bankingsystem.application.dto.MessageResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.user.dto.UserRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<MessageResponseDTO> create(@RequestBody @Valid UserRequestDTO requestDTO) {
        MessageResponseDTO createUser = userService.create(requestDTO);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(createUser);
    }
}
