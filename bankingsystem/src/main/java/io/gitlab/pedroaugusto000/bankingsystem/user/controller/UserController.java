package io.gitlab.pedroaugusto000.bankingsystem.user.controller;

import io.gitlab.pedroaugusto000.bankingsystem.application.dto.MessageResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.security.CustomUserDetails;
import io.gitlab.pedroaugusto000.bankingsystem.user.dto.UserChangeEmailDTO;
import io.gitlab.pedroaugusto000.bankingsystem.user.dto.UserRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.user.dto.UserResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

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

    @GetMapping("/me")
    public ResponseEntity<UserResponseDTO> getCurrentUserProfile(@AuthenticationPrincipal CustomUserDetails userDetails) {
        UserResponseDTO getUser = userService.getCurrentUserProfile(userDetails.getId());
        return ResponseEntity.ok(getUser);
    }

    @PatchMapping("/me/email")
    public ResponseEntity<MessageResponseDTO> changeEmail(
            @RequestBody @Valid UserChangeEmailDTO requestDTO,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        MessageResponseDTO changeEmailService = userService.changeEmail(requestDTO, userDetails.getId());
        return ResponseEntity.accepted().body(changeEmailService);
    }
}
