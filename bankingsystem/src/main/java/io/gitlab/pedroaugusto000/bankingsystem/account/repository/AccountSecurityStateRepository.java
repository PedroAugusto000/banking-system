package io.gitlab.pedroaugusto000.bankingsystem.account.repository;

import io.gitlab.pedroaugusto000.bankingsystem.account.model.AccountSecurityState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AccountSecurityStateRepository extends JpaRepository<AccountSecurityState, UUID> {
}
