package io.github.red9xela.tracker.repository;

import io.github.red9xela.tracker.model.Transaction;

import java.util.List;
import java.util.Optional;

public interface TransactionRepository {

    Transaction save(Transaction transaction);

    Optional<Transaction> findById(Long id);

    List<Transaction> findAll();

    boolean deleteById(Long id);
}
