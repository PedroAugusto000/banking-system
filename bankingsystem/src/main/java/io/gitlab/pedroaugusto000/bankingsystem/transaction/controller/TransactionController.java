package io.gitlab.pedroaugusto000.bankingsystem.transaction.controller;

import io.gitlab.pedroaugusto000.bankingsystem.auth.security.CustomUserDetails;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.dto.DepositRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.dto.TransactionResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.dto.TransferFundRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.dto.WithdrawRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.model.Transaction;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.service.TransactionService;
import jakarta.validation.Valid;
import org.apache.coyote.Response;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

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

    @PostMapping("/transfer/{accountId}")
    public ResponseEntity<TransactionResponseDTO> transferFund(
            @PathVariable("accountId") UUID accountId,
            @RequestBody @Valid TransferFundRequestDTO requestDTO,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        TransactionResponseDTO transference = transactionService.transferFund(accountId, requestDTO, userDetails.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(transference);
    }

    @GetMapping("{transactionId}")
    public ResponseEntity<TransactionResponseDTO> getTransactionDetails(
            @PathVariable("transactionId") UUID transactionId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        TransactionResponseDTO findTransaction = transactionService.getTransactionDetails(transactionId, userDetails.getId());
        return ResponseEntity.ok(findTransaction);
    }

    @GetMapping("/statement/{accountId}")
    public ResponseEntity<Page<TransactionResponseDTO>> getStatement(
            @PathVariable UUID accountId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endDate,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        return ResponseEntity.ok(
                transactionService.getStatement(accountId, userDetails.getId(), startDate, endDate, pageable));
    }
}
