package io.gitlab.pedroaugusto000.bankingsystem.account.repository;

import io.gitlab.pedroaugusto000.bankingsystem.account.model.Account;
import io.gitlab.pedroaugusto000.bankingsystem.account.model.enums.AccountStatus;
import io.gitlab.pedroaugusto000.bankingsystem.account.model.enums.AccountType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AccountRepository extends JpaRepository<Account, UUID> {

    boolean existsByUserIdAndAccountTypeAndStatusNot(UUID userId, AccountType accountType, AccountStatus status);

    List<Account> findAllByUserIdOrderByCreatedAtAsc(UUID userId);

    Optional<Account> findByIdAndUserId(UUID id, UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.user.id = :userId AND a.status = :status ORDER BY a.id")
    List<Account> findByUserIdAndStatusForUpdate(@Param("userId") UUID userId,
                                                 @Param("status") AccountStatus status);

    @Query("select a.id from Account a where a.accountNumber = :number")
    Optional<UUID> findIdByAccountNumber(@Param("number") String number);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id in :ids order by a.id")
    List<Account> findAllByIdForUpdate(@Param("ids") Collection<UUID> ids);

    @Query("select a.id from Account a where a.id = :accountId and a.user.id = :userId")
    Optional<UUID> findIdByIdAndUserId(@Param("accountId") UUID accountId,
                                       @Param("userId") UUID userId);

    boolean existsByAccountNumber(String accountNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id = :id")
    Optional<Account> findByIdForUpdate(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id = :id and a.user.id = :userId")
    Optional<Account> findByIdAndUserIdForUpdate(@Param("id") UUID id,
                                                 @Param("userId") UUID userId);
}
