package io.github.red9xela.tracker.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public record Transaction(
        Long id,
        TransactionType type,
        BigDecimal amount,
        Category category,
        LocalDate date,
        String description
) {

    public Transaction {
        Objects.requireNonNull(type, "Transaction type must not be null");
        Objects.requireNonNull(amount, "Transaction amount must not be null");
        Objects.requireNonNull(category, "Transaction category must not be null");
        Objects.requireNonNull(date, "Transaction date must not be null");
    }

    public Transaction(
            TransactionType type,
            BigDecimal amount,
            Category category,
            LocalDate date,
            String description
    ) {
        this(null, type, amount, category, date, description);
    }

    public Transaction withId(Long id) {
        return new Transaction(id, type, amount, category, date, description);
    }
}
