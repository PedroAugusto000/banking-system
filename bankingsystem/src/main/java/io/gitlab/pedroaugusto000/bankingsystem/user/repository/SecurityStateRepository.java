package io.gitlab.pedroaugusto000.bankingsystem.user.repository;

import io.gitlab.pedroaugusto000.bankingsystem.user.model.UserSecurityState;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SecurityStateRepository extends JpaRepository<UserSecurityState, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from UserSecurityState s where s.user.email = :email")
    Optional<UserSecurityState> findByUserEmailForUpdate(@Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM UserSecurityState s WHERE s.userId = :userId")
    Optional<UserSecurityState> findByIdForUpdate(@Param("user_id") UUID userId);
}
