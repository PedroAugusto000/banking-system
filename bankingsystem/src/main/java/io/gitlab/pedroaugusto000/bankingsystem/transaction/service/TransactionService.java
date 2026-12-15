package io.gitlab.pedroaugusto000.bankingsystem.transaction.service;

import io.gitlab.pedroaugusto000.bankingsystem.account.model.Account;
import io.gitlab.pedroaugusto000.bankingsystem.account.model.enums.AccountStatus;
import io.gitlab.pedroaugusto000.bankingsystem.account.repository.AccountRepository;
import io.gitlab.pedroaugusto000.bankingsystem.application.exception.ResourceNotFoundException;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.dto.DepositRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.dto.TransactionResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.dto.TransferFundRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.dto.WithdrawRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.exception.AccountNotActiveException;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.exception.InsufficientBalanceException;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.exception.InvalidDateRangeException;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.exception.SameAccountTransferException;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.model.Transaction;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.model.enums.TransactionStatus;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.model.enums.TransactionType;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.repository.TransactionRepository;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.repository.specs.TransactionSpecification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TransactionService {

    private static final String DEFAULT_CURRENCY = "BRL";

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;

    public TransactionService(TransactionRepository transactionRepository, AccountRepository accountRepository) {
        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
    }

    @Transactional
    public TransactionResponseDTO depositFund(DepositRequestDTO requestDTO) {
        BigDecimal amount = requestDTO.amount();

        Account destinationAccount = accountRepository.findByIdForUpdate(requestDTO.toAccountId())
                .orElseThrow(this::accountNotFound);

        if (destinationAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new AccountNotActiveException("Cannot deposit funds into an inactive or closed account.");
        }

        destinationAccount.deposit(amount);
        accountRepository.save(destinationAccount);

        Transaction transaction = new Transaction(
                null,
                requestDTO.toAccountId(),
                amount,
                DEFAULT_CURRENCY,
                TransactionType.DEPOSIT,
                TransactionStatus.COMPLETED,
                requestDTO.description()
        );

        transactionRepository.save(transaction);

        return TransactionResponseDTO.from(transaction);
    }

    @Transactional
    public TransactionResponseDTO withdrawFund(WithdrawRequestDTO requestDTO, UUID userId) {
        BigDecimal amount = requestDTO.amount();

        Account account = accountRepository.findByIdAndUserIdForUpdate(requestDTO.fromAccountId(), userId).orElseThrow(this::accountNotFound);

        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new AccountNotActiveException("Cannot withdraw funds into an inactive or closed account.");
        }

        if(amount.compareTo(account.getBalance()) > 0) {
            throw new InsufficientBalanceException();
        }

        Transaction transaction = new Transaction(
                requestDTO.fromAccountId(),
                null,
                amount,
                DEFAULT_CURRENCY,
                TransactionType.WITHDRAWAL,
                TransactionStatus.COMPLETED,
                requestDTO.description()
        );

        account.withdraw(requestDTO.amount());

        transactionRepository.save(transaction);

        return TransactionResponseDTO.from(transaction);
    }

    @Transactional
    public TransactionResponseDTO transferFund(UUID accountId, TransferFundRequestDTO requestDTO, UUID userId) {
        BigDecimal amount = requestDTO.amount();

        UUID sourceId = accountRepository.findIdByIdAndUserId(accountId, userId)
                .orElseThrow(this::accountNotFound);
        UUID destinationId = accountRepository.findIdByAccountNumber(requestDTO.toAccountNumber())
                .orElseThrow(this::destinationUnavailable);

        if (sourceId.equals(destinationId)) {
            throw new SameAccountTransferException();
        }

        Map<UUID, Account> accounts = accountRepository
                .findAllByIdForUpdate(List.of(sourceId, destinationId))
                .stream()
                .collect(Collectors.toMap(Account::getId, Function.identity()));

        Account source = accounts.get(sourceId);
        Account destination = accounts.get(destinationId);

        if(source == null || destination == null) {
            throw accountNotFound();
        }
        if (source.getStatus() != AccountStatus.ACTIVE
                || destination.getStatus() != AccountStatus.ACTIVE) {
            throw destinationUnavailable();
        }

        source.debit(amount);
        destination.credit(amount);

        Transaction transaction = new Transaction(
                sourceId,
                destinationId,
                amount,
                DEFAULT_CURRENCY,
                TransactionType.TRANSFER,
                TransactionStatus.COMPLETED,
                requestDTO.description()
        );

        transactionRepository.save(transaction);

        return TransactionResponseDTO.from(transaction);
    }

    @Transactional(readOnly = true)
    public TransactionResponseDTO getTransactionDetails(UUID transactionId, UUID userId) {
        Transaction transaction = transactionRepository
                .findByIdAndParticipantUserId(transactionId, userId)
                .orElseThrow(this::transactionNotFound);

        return TransactionResponseDTO.from(transaction);
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponseDTO> getStatement(UUID accountId, UUID userId,
                                                     Instant startDate, Instant endDate,
                                                     Pageable pageable) {

        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new InvalidDateRangeException();
        }

        accountRepository.findIdByIdAndUserId(accountId, userId)
                .orElseThrow(this::accountNotFound);

        Specification<Transaction> spec = Specification
                .where(TransactionSpecification.involvesAccount(accountId))
                .and(TransactionSpecification.createdAtOrAfter(startDate))
                .and(TransactionSpecification.createdAtOrBefore(endDate));

        return transactionRepository.findAll(spec, pageable)
                .map(t -> TransactionResponseDTO.from(t));
    }

    // Private methods - Utils
    private ResourceNotFoundException accountNotFound() {
        return new ResourceNotFoundException("Account not found.", "Account not found.");
    }

    private ResourceNotFoundException transactionNotFound() {
        return new ResourceNotFoundException("Transaction not found.", "Transaction not found.");
    }

    private ResourceNotFoundException destinationUnavailable() {
        return new ResourceNotFoundException(
                "Destination account unavailable.",
                "Destination account unavailable.");
    }
}
