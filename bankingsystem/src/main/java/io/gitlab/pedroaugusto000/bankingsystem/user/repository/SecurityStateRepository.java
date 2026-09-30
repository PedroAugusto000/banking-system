package io.gitlab.pedroaugusto000.bankingsystem.user.repository;

import io.gitlab.pedroaugusto000.bankingsystem.user.model.UserSecurityState;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SecurityStateRepository extends JpaRepository<UserSecurityState, UUID> {
}
