package io.gitlab.pedroaugusto000.bankingsystem.transaction.repository;

import io.gitlab.pedroaugusto000.bankingsystem.transaction.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {
}
