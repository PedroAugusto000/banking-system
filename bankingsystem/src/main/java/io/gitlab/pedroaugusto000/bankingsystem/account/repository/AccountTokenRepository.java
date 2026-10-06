package io.gitlab.pedroaugusto000.bankingsystem.account.repository;

import io.gitlab.pedroaugusto000.bankingsystem.account.model.AccountToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AccountTokenRepository extends JpaRepository<AccountToken, UUID> {
}
