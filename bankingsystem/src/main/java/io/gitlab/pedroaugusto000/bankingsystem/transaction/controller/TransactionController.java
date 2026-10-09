package io.gitlab.pedroaugusto000.bankingsystem.transaction.controller;

import io.gitlab.pedroaugusto000.bankingsystem.auth.security.CustomUserDetails;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.dto.DepositRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.dto.TransactionResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.dto.WithdrawRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping("/deposit")
    public ResponseEntity<TransactionResponseDTO> depositFund(
            @RequestBody @Valid DepositRequestDTO requestDTO,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        TransactionResponseDTO deposit = transactionService.depositFund(requestDTO, userDetails.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(deposit);
    }

    @PostMapping("/withdraw")
    public ResponseEntity<TransactionResponseDTO> withdrawFund(
            @RequestBody @Valid WithdrawRequestDTO requestDTO,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        TransactionResponseDTO withdraw = transactionService.withdrawFund(requestDTO, userDetails.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(withdraw);
    }
}
