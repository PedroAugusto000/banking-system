package io.gitlab.pedroaugusto000.bankingsystem.account.service;

import io.gitlab.pedroaugusto000.bankingsystem.account.dto.AccountRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.account.dto.AccountResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.account.dto.BalanceResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.account.exception.AccountTypeAlreadyExistException;
import io.gitlab.pedroaugusto000.bankingsystem.account.model.Account;
import io.gitlab.pedroaugusto000.bankingsystem.account.model.enums.AccountStatus;
import io.gitlab.pedroaugusto000.bankingsystem.account.repository.AccountRepository;
import io.gitlab.pedroaugusto000.bankingsystem.application.exception.ResourceNotFoundException;
import io.gitlab.pedroaugusto000.bankingsystem.auth.security.CustomUserDetails;
import io.gitlab.pedroaugusto000.bankingsystem.user.model.User;
import io.gitlab.pedroaugusto000.bankingsystem.user.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;
import java.util.UUID;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;

    private static final SecureRandom RANDOM = new SecureRandom();

    public AccountService(AccountRepository accountRepository, UserRepository userRepository) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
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

        Account saveAccount = accountRepository.save(account);

        return AccountResponseDTO.from(saveAccount);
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

    // Private methods - utils
    private String generateAccountNumber() {
        return String.format("%09d", RANDOM.nextInt(1_000_000_000));
    }
}
