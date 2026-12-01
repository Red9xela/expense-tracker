package io.github.red9xela.tracker.service;

import io.github.red9xela.tracker.exception.ValidationException;
import io.github.red9xela.tracker.model.Transaction;
import io.github.red9xela.tracker.model.TransactionType;
import io.github.red9xela.tracker.repository.TransactionRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public class ReportService {

    private static final int TOP_EXPENSES_LIMIT = 5;

    private final TransactionRepository transactionRepository;

    public ReportService(TransactionRepository transactionRepository) {
        this.transactionRepository = Objects.requireNonNull(
                transactionRepository,
                "transactionRepository must not be null"
        );
    }

    public BigDecimal getTotalBalance() {
        return transactionRepository.findAll().stream()
                .map(tx -> tx.type() == TransactionType.INCOME
                        ? tx.amount()
                        : tx.amount().negate())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Map<String, BigDecimal> getExpensesByCategory(YearMonth month) {
        if (month == null) {
            throw new ValidationException("Месяц не может быть пустым");
        }

        List<Transaction> monthlyTransactions = transactionRepository.findBetween(
                month.atDay(1),
                month.atEndOfMonth()
        );

        Map<String, BigDecimal> totalsByCategory = monthlyTransactions.stream()
                .filter(tx -> tx.type() == TransactionType.EXPENSE)
                .collect(Collectors.groupingBy(
                        tx -> tx.category().name(),
                        Collectors.reducing(BigDecimal.ZERO, Transaction::amount, BigDecimal::add)
                ));

        LinkedHashMap<String, BigDecimal> sorted = totalsByCategory.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (first, second) -> first,
                        LinkedHashMap::new
                ));

        return Collections.unmodifiableMap(sorted);
    }

    public List<Transaction> getTop5Expenses(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ValidationException("Начальная дата не может быть позже конечной");
        }

        List<Transaction> transactions = (from == null && to == null)
                ? transactionRepository.findAll()
                : transactionRepository.findBetween(from, to);

        return transactions.stream()
                .filter(tx -> tx.type() == TransactionType.EXPENSE)
                .sorted(Comparator.comparing(Transaction::amount).reversed()
                        .thenComparing(Transaction::date, Comparator.reverseOrder()))
                .limit(TOP_EXPENSES_LIMIT)
                .toList();
    }
}
