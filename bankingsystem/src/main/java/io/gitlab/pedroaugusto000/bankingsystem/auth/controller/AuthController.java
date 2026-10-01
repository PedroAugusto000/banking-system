package io.gitlab.pedroaugusto000.bankingsystem.auth.controller;

import io.gitlab.pedroaugusto000.bankingsystem.auth.dto.LoginRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.dto.LoginResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.dto.RefreshRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.dto.RefreshResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.security.CustomUserDetails;
import io.gitlab.pedroaugusto000.bankingsystem.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@RequestBody @Valid LoginRequestDTO requestDTO) {
        LoginResponseDTO login = authService.login(requestDTO);
        return ResponseEntity.ok(login);
    }

    @PostMapping("/refresh")
    public ResponseEntity<RefreshResponseDTO> refresh(@RequestBody @Valid RefreshRequestDTO requestDTO) {
        RefreshResponseDTO refreshToken = authService.refreshToken(requestDTO);
        return ResponseEntity.ok(refreshToken);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal CustomUserDetails userDetails) {
        authService.logout(userDetails.getId());
        return ResponseEntity.noContent().build();
    }
}
