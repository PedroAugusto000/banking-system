package io.gitlab.pedroaugusto000.bankingsystem.account.service;

import io.gitlab.pedroaugusto000.bankingsystem.account.dto.AccountRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.account.dto.AccountResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.account.dto.BalanceResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.account.dto.ClosureAccountResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.account.exception.*;
import io.gitlab.pedroaugusto000.bankingsystem.account.model.Account;
import io.gitlab.pedroaugusto000.bankingsystem.account.model.AccountSecurityState;
import io.gitlab.pedroaugusto000.bankingsystem.account.model.enums.AccountStatus;
import io.gitlab.pedroaugusto000.bankingsystem.account.repository.AccountRepository;
import io.gitlab.pedroaugusto000.bankingsystem.account.repository.AccountSecurityStateRepository;
import io.gitlab.pedroaugusto000.bankingsystem.application.dto.CodeRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.application.dto.MessageResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.application.exception.ResourceNotFoundException;
import io.gitlab.pedroaugusto000.bankingsystem.application.notification.NotificationService;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.User;
import io.gitlab.pedroaugusto000.bankingsystem.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AccountSecurityStateRepository accountSecurityStateRepository;

    private static final SecureRandom RANDOM = new SecureRandom();

    public AccountService(AccountRepository accountRepository, UserRepository userRepository, NotificationService notificationService, AccountSecurityStateRepository accountSecurityStateRepository) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.accountSecurityStateRepository = accountSecurityStateRepository;
    }

    // Open banking account
    @Transactional
    public AccountResponseDTO createAcc(AccountRequestDTO requestDTO, UUID userId) {
        User user = userRepository.findById(userId).orElseThrow(
                () -> new ResourceNotFoundException("User Not Found.", "User not found."));

        if (accountRepository.existsByUserIdAndAccountTypeAndStatusNot(
                userId, requestDTO.accountType(), AccountStatus.CLOSED)) {
            throw new AccountTypeAlreadyExistException();
        }

        // Create account
        Account account = new Account(
                user,
                generateAccountNumber(),
                requestDTO.accountType()
        );

        Account saved = accountRepository.save(account);
        accountSecurityStateRepository.save(new AccountSecurityState(saved));

        return AccountResponseDTO.from(saved);
    }

    // List user account
    @Transactional(readOnly = true)
    public List<AccountResponseDTO> listUserAccounts(UUID userId) {
        List<Account> accountList = accountRepository.findAllByUserIdOrderByCreatedAtAsc(userId);
        return accountList.stream().map(AccountResponseDTO::from).toList();
    }

    // Get user account by ID
    @Transactional(readOnly = true)
    public AccountResponseDTO getAccountById(UUID accountId, UUID userId) {
        Account findAccount = accountRepository.findById(accountId).orElseThrow(
                () -> new ResourceNotFoundException("Account not found.", "Account not found."));

        if(!findAccount.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Account not found.", "Account not found.");
        }
        return AccountResponseDTO.from(findAccount);
    }

    // Get Account Balance
    @Transactional(readOnly = true)
    public BalanceResponseDTO getAccountBalance(UUID accountId, UUID userId) {
        Account findAccount = accountRepository.findById(accountId).orElseThrow(
                () -> new ResourceNotFoundException("Account not found.", "Account not found."));

        if(!findAccount.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Account not found.", "Account not found.");
        }

        return new BalanceResponseDTO(
                accountId,
                findAccount.getAccountNumber(),
                findAccount.getBalance(),
                "BRL"
        );
    }

    // Close Account (Request)
    @Transactional
    public MessageResponseDTO closeAccountRequest(UUID accountId, UUID userId) {
        Account account = accountRepository.findById(accountId).orElseThrow(
                () -> accountNotFound());

        // Verify user account - It's not the user? not found
        if(!userId.equals(account.getUser().getId())) {
            throw accountNotFound();
        }

        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new IllegalStateException("Account already closed.");
        }

        if(account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new AccountHasBalanceException();
        }

        AccountSecurityState accountSecurityState = accountSecurityStateRepository.findById(accountId).orElseThrow(() ->
                new ResourceNotFoundException("Account token not found.", "Account token not found."));

        // Generate token code
        String code = String.format("%06d", new SecureRandom().nextInt(1_000_000));
        String codeHash = generateTokenHash(code);

        // Set codeHash and expiresAt
        Instant now = Instant.now();
        accountSecurityState.startClosureRequest(codeHash, now);

        String recipientEmail = account.getUser().getEmail();

        accountSecurityStateRepository.save(accountSecurityState);

        notificationService.sendAccountCodeClosure(recipientEmail, code);

        return new MessageResponseDTO("A confirmation email has been sent. The code expires in 5 minutes.");
    }

    // Close Account - Confirm
    @Transactional
    public ClosureAccountResponseDTO closeAccountConfirm(CodeRequestDTO requestDTO, UUID accountId, UUID userId) {

        Account account = accountRepository.findByIdForUpdate(accountId).orElseThrow(
                () -> accountNotFound());

        if(!userId.equals(account.getUser().getId())) {
            throw accountNotFound();
        }

        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new IllegalStateException("Account already closed.");
        }

        if(account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new AccountHasBalanceException();
        }

        AccountSecurityState accountSecurityState = accountSecurityStateRepository.findById(accountId).orElseThrow(() ->
                new ResourceNotFoundException("Account token not found.", "Account token not found."));

        if(accountSecurityState.getCodeHashClosureRequest() == null || accountSecurityState.getCodeClosureRequestExpiresAt() == null) {
            throw new NoPendingClosureException();
        }

        String codeHash = generateTokenHash(requestDTO.code());

        if(!accountSecurityState.getCodeHashClosureRequest().equals(codeHash)) {
            throw new InvalidClosureCodeException();
        }

        // Verify expireAt
        Instant expireAt = accountSecurityState.getCodeClosureRequestExpiresAt();
        boolean codeIsExpired = expireAt.isBefore(Instant.now()); // It's expired == true
        if(codeIsExpired) {
            throw new ExpiredClosureCodeException();
        }

        account.closeAccount();

        accountSecurityState.resetClosureRequest();

        accountSecurityStateRepository.save(accountSecurityState);

        return new ClosureAccountResponseDTO(
                accountId,
                account.getAccountNumber(),
                account.getStatus(),
                account.getUpdatedAt()
        );
    }

    // Private methods - utils
    private String generateAccountNumber() {
        String accountNumber;

        do {
            accountNumber = String.format("%09d", RANDOM.nextInt(1_000_000_000));
        } while(accountRepository.existsByAccountNumber(accountNumber));
        return accountNumber;
    }

    private String generateTokenHash(String code) {
        try{
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = messageDigest.digest(code.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        }catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 Algorithm failed", ex);
        }
    }

    private ResourceNotFoundException accountNotFound() {
        return new ResourceNotFoundException("Account not found.", "Account not found.");
    }
}
