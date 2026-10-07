package io.gitlab.pedroaugusto000.bankingsystem.account.repository;

import io.gitlab.pedroaugusto000.bankingsystem.account.model.Account;
import io.gitlab.pedroaugusto000.bankingsystem.account.model.enums.AccountStatus;
import io.gitlab.pedroaugusto000.bankingsystem.account.model.enums.AccountType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Repository
public interface AccountRepository extends JpaRepository<Account, UUID> {

    boolean existsByUserIdAndAccountTypeAndStatusNot(UUID userId, AccountType accountType, AccountStatus status);

    List<Account> findAllByUserIdOrderByCreatedAtAsc(UUID userId);

    List<Account> findByUserIdAndStatus(UUID userId, AccountStatus status);
}
