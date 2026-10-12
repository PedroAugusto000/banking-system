package io.gitlab.pedroaugusto000.bankingsystem.transaction.repository.specs;

import io.gitlab.pedroaugusto000.bankingsystem.transaction.model.Transaction;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.UUID;

public final class TransactionSpecification {

    private TransactionSpecification() {}

    public static Specification<Transaction> involvesAccount(UUID accountId) {
        return(root, query, cb) -> cb.or(
                cb.equal(root.get("fromAccountId"), accountId),
                cb.equal(root.get("toAccountId"), accountId)
        );
    }

    public static Specification<Transaction> createdAtOrAfter(Instant startDate) {
        return (root, query, cb) -> startDate == null
                ? cb.conjunction()
                : cb.greaterThanOrEqualTo(root.get("createdAt"), startDate);
    }

    public static Specification<Transaction> createdAtOrBefore(Instant endDate) {
        return (root, query, cb) -> endDate == null
                ? cb.conjunction()
                : cb.lessThanOrEqualTo(root.get("createdAt"), endDate);
    }
}
