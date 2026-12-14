package io.gitlab.pedroaugusto000.bankingsystem.user.controller;

import io.gitlab.pedroaugusto000.bankingsystem.application.dto.MessageResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.security.CustomUserDetails;
import io.gitlab.pedroaugusto000.bankingsystem.user.dto.*;
import io.gitlab.pedroaugusto000.bankingsystem.user.service.UserRegistrationService;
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
    private final UserRegistrationService userRegistrationService;

    public UserController(UserService userService, UserRegistrationService userRegistrationService) {
        this.userService = userService;
        this.userRegistrationService = userRegistrationService;
    }

    @PostMapping
    public ResponseEntity<MessageResponseDTO> create(@RequestBody @Valid UserRequestDTO requestDTO) {
        MessageResponseDTO createUser = userRegistrationService.create(requestDTO);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(createUser);
    }

    @PostMapping("/activation")
    public ResponseEntity<MessageResponseDTO> activateUserAccount(@RequestBody @Valid UserActivateAccountDTO dto) {
        return ResponseEntity.ok(userService.activateUserAccount(dto));
    }

    @PostMapping("/activation/resend")
    public ResponseEntity<MessageResponseDTO> resendActivateCode(@RequestBody @Valid EmailRequestDTO request) {
        return ResponseEntity.accepted().body(userService.resendActivateCode(request));
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponseDTO> getCurrentUserProfile(@AuthenticationPrincipal CustomUserDetails userDetails) {
        UserResponseDTO getUser = userService.getCurrentUserProfile(userDetails.getId());
        return ResponseEntity.ok(getUser);
    }

    @PutMapping("/me")
    public ResponseEntity<UserResponseDTO> updateUserProfile(
            @RequestBody @Valid UserUpdateDTO requestDTO,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        UserResponseDTO userUpdate = userService.updateUserProfile(requestDTO, userDetails.getId());
        return ResponseEntity.ok(userUpdate);
    }

    @PatchMapping("/me/password")
    public ResponseEntity<Void> changePassword(
            @RequestBody @Valid UserChangePasswordDTO requestDTO,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        userService.changePassword(requestDTO, userDetails.getId());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/me/email")
    public ResponseEntity<MessageResponseDTO> changeEmail(
            @RequestBody @Valid UserChangeEmailDTO requestDTO,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        MessageResponseDTO changeEmailService = userService.changeEmail(requestDTO, userDetails.getId());
        return ResponseEntity.accepted().body(changeEmailService);
    }

    @PatchMapping("/me/confirm-email")
    public ResponseEntity<MessageResponseDTO> confirmChangeEmail(
            @RequestBody @Valid VerificationCodeEmailChangeDTO requestDTO,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        MessageResponseDTO confirmEmail = userService.confirmChangeEmail(requestDTO, userDetails.getId());
        return ResponseEntity.ok(confirmEmail);

    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> deactivateUser(@AuthenticationPrincipal CustomUserDetails userDetails) {
        userService.deactivateUser(userDetails.getId());
        return ResponseEntity.noContent().build();
    }
}
