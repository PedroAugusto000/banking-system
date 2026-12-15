package io.gitlab.pedroaugusto000.bankingsystem.account.controller;

import io.gitlab.pedroaugusto000.bankingsystem.account.dto.AccountRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.account.dto.AccountResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.account.dto.BalanceResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.account.dto.ClosureAccountResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.account.service.AccountRegistrationService;
import io.gitlab.pedroaugusto000.bankingsystem.account.service.AccountService;
import io.gitlab.pedroaugusto000.bankingsystem.application.dto.CodeRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.application.dto.MessageResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;
    private final AccountRegistrationService accountRegistrationService;

    public AccountController(AccountService accountService, AccountRegistrationService accountRegistrationService) {
        this.accountService = accountService;
        this.accountRegistrationService = accountRegistrationService;
    }

    // Create banking account
    @PostMapping
    public ResponseEntity<AccountResponseDTO> createAcc(
            @RequestBody @Valid AccountRequestDTO requestDTO,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        AccountResponseDTO createService = accountRegistrationService.create(requestDTO, userDetails.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(createService);
    }

    // List user accounts
    @GetMapping
    public ResponseEntity<List<AccountResponseDTO>> listUserAccounts(@AuthenticationPrincipal CustomUserDetails userDetails) {
        List<AccountResponseDTO> listAccount = accountService.listUserAccounts(userDetails.getId());
        return ResponseEntity.ok(listAccount);
    }

    // Get User Account By ID
    @GetMapping("/{accountId}")
    public ResponseEntity<AccountResponseDTO> getAccountById(
            @PathVariable("accountId") UUID accountId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(accountService.getAccountById(accountId, userDetails.getId()));
    }

    // Get Account Balance
    @GetMapping("/{accountId}/balance")
    public ResponseEntity<BalanceResponseDTO> getAccountBalance(
            @PathVariable("accountId") UUID accountId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        BalanceResponseDTO consultBalance = accountService.getAccountBalance(accountId, userDetails.getId());
        return ResponseEntity.ok(consultBalance);
    }

    // Close Account - Request
    @PostMapping("/{accountId}/closure-request")
    public ResponseEntity<MessageResponseDTO> closeAccountRequest(
            @PathVariable("accountId") UUID accountId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        MessageResponseDTO closureRequest = accountService.closeAccountRequest(accountId, userDetails.getId());
        return ResponseEntity.accepted().body(closureRequest);
    }

    // Close Account - Confirm
    @PostMapping("/{accountId}/closure-confirmation")
    public ResponseEntity<ClosureAccountResponseDTO> closeAccountConfirm(
            @RequestBody @Valid CodeRequestDTO requestDTO,
            @PathVariable("accountId") UUID accountId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        ClosureAccountResponseDTO closureConfirm = accountService.closeAccountConfirm(requestDTO, accountId, userDetails.getId());
        return ResponseEntity.ok(closureConfirm);
    }
}
