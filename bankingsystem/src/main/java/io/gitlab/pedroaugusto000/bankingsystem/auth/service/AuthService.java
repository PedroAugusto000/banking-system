package io.gitlab.pedroaugusto000.bankingsystem.auth.service;

import io.gitlab.pedroaugusto000.bankingsystem.auth.dto.LoginRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.dto.LoginResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.security.CustomUserDetails;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    // Login
    public LoginResponseDTO login(LoginRequestDTO dto) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.cpf(), dto.senha())
        );

        CustomUserDetails user = (CustomUserDetails) auth.getPrincipal();

        String accessToken = jwtService.generateAccessToken(user.getId(), user.getTokenVersion());
        String refreshToken = jwtService.generateRefreshToken(user.getId(), user.getTokenVersion());

        return new LoginResponseDTO(
                accessToken,
                refreshToken,
                user.getId(),
                jwtService.getAccessTokenExpirationSeconds(),
                jwtService.getRefreshTokenExpirationSeconds()
        );
    }
}
