package io.gitlab.pedroaugusto000.bankingsystem.transaction.repository;

import io.gitlab.pedroaugusto000.bankingsystem.transaction.model.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID>, JpaSpecificationExecutor<Transaction> {

    // Ownership
    @Query("""
    select t from Transaction t
    where t.id = :transactionId
      and (
        t.fromAccountId in (select a.id from Account a where a.user.id = :userId)
        or t.toAccountId in (select a.id from Account a where a.user.id = :userId)
      )
    """)
    Optional<Transaction> findByIdAndParticipantUserId(@Param("transactionId") UUID transactionId,
                                                       @Param("userId") UUID userId);

    @Query("""
    select t from Transaction t
    where t.fromAccountId = :accountId
       or t.toAccountId = :accountId
    """)
    Page<Transaction> findStatement(@Param("accountId") UUID accountId, Pageable pageable);
}
