package io.gitlab.pedroaugusto000.bankingsystem.account.service;

import io.gitlab.pedroaugusto000.bankingsystem.account.dto.AccountRequestDTO;
import io.gitlab.pedroaugusto000.bankingsystem.account.dto.AccountResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.account.exception.AccountTypeAlreadyExistException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class AccountRegistrationService {

    private static final String ACCOUNT_UNIQUE_INDEX =
            "uk_account_user_type_active";

    private final AccountService accountService;

    public AccountRegistrationService(AccountService accountService) {
        this.accountService = accountService;
    }

    public AccountResponseDTO create(
            AccountRequestDTO requestDTO,
            UUID userId
    ) {
        try {
            return accountService.createAccount(requestDTO, userId);

        } catch (DataIntegrityViolationException e) {

            if (isAccountTypeDuplicate(e)) {
                throw new AccountTypeAlreadyExistException();
            }

            throw e;
        }
    }

    private boolean isAccountTypeDuplicate(Throwable exception) {
        Throwable cause = exception;

        while (cause != null) {
            if (cause instanceof org.hibernate.exception.ConstraintViolationException violation) {
                return ACCOUNT_UNIQUE_INDEX.equals(violation.getConstraintName());
            }

            cause = cause.getCause();
        }

        return false;
    }
}
