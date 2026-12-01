package io.github.red9xela.tracker.repository;

import io.github.red9xela.tracker.model.Transaction;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryTransactionRepository implements TransactionRepository {

    private final Map<Long, Transaction> storage = new LinkedHashMap<>();
    private long nextId = 1L;

    @Override
    public Transaction save(Transaction transaction) {
        if (transaction.id() == null) {
            Transaction saved = transaction.withId(nextId++);
            storage.put(saved.id(), saved);
            return saved;
        }
        storage.put(transaction.id(), transaction);
        return transaction;
    }

    @Override
    public Optional<Transaction> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Transaction> findAll() {
        return List.copyOf(storage.values());
    }

    @Override
    public List<Transaction> findBetween(LocalDate from, LocalDate to) {
        return storage.values().stream()
                .filter(tx -> from == null || !tx.date().isBefore(from))
                .filter(tx -> to == null || !tx.date().isAfter(to))
                .toList();
    }

    @Override
    public boolean deleteById(Long id) {
        return storage.remove(id) != null;
    }
}
