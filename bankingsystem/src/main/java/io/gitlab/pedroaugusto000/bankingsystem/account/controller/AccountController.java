package io.gitlab.pedroaugusto000.bankingsystem.account.controller;

import io.gitlab.pedroaugusto000.bankingsystem.account.dto.AccountRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.account.dto.AccountResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.account.service.AccountService;
import io.gitlab.pedroaugusto000.bankingsystem.auth.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    // Create banking account
    @PostMapping
    public ResponseEntity<AccountResponseDTO> createAcc(
            @RequestBody @Valid AccountRequestDTO requestDTO,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        AccountResponseDTO createService = accountService.createAcc(requestDTO, userDetails.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(createService);
    }
}
