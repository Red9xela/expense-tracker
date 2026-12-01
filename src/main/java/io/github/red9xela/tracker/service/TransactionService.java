package io.github.red9xela.tracker.service;

import io.github.red9xela.tracker.exception.EntityNotFoundException;
import io.github.red9xela.tracker.exception.ValidationException;
import io.github.red9xela.tracker.model.Category;
import io.github.red9xela.tracker.model.Transaction;
import io.github.red9xela.tracker.model.TransactionType;
import io.github.red9xela.tracker.repository.CategoryRepository;
import io.github.red9xela.tracker.repository.TransactionRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class TransactionService {

    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;

    public TransactionService(
            CategoryRepository categoryRepository,
            TransactionRepository transactionRepository
    ) {
        this.categoryRepository = Objects.requireNonNull(categoryRepository, "categoryRepository must not be null");
        this.transactionRepository = Objects.requireNonNull(transactionRepository, "transactionRepository must not be null");
    }

    public Category addCategory(String name) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Название категории не может быть пустым");
        }
        String normalizedName = name.trim();
        if (categoryRepository.findByNameIgnoreCase(normalizedName).isPresent()) {
            throw new ValidationException("Категория уже существует: " + normalizedName);
        }
        return categoryRepository.save(new Category(normalizedName));
    }

    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    public Transaction addTransaction(
            TransactionType type,
            BigDecimal amount,
            String categoryName,
            LocalDate date,
            String description
    ) {
        if (type == null) {
            throw new ValidationException("Тип операции не может быть пустым");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Сумма операции должна быть больше нуля");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new ValidationException("Сумма не может содержать больше двух знаков после запятой");
        }
        if (categoryName == null || categoryName.isBlank()) {
            throw new ValidationException("Категория не может быть пустой");
        }
        if (date == null) {
            throw new ValidationException("Дата операции не может быть пустой");
        }

        String trimmedCategory = categoryName.trim();
        Category category = categoryRepository.findByNameIgnoreCase(trimmedCategory)
                .orElseThrow(() -> new EntityNotFoundException("Категория не найдена: " + trimmedCategory));

        String normalizedDescription = (description == null || description.isBlank())
                ? null
                : description.trim();
        BigDecimal normalizedAmount = amount.setScale(2, RoundingMode.UNNECESSARY);

        Transaction transaction = new Transaction(type, normalizedAmount, category, date, normalizedDescription);
        return transactionRepository.save(transaction);
    }

    public List<Transaction> findTransactions(
            LocalDate from,
            LocalDate to,
            String categoryName,
            TransactionType type
    ) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ValidationException("Начальная дата не может быть позже конечной");
        }

        Category filterCategory = null;
        if (categoryName != null && !categoryName.isBlank()) {
            String trimmed = categoryName.trim();
            filterCategory = categoryRepository.findByNameIgnoreCase(trimmed)
                    .orElseThrow(() -> new EntityNotFoundException("Категория не найдена: " + trimmed));
        }

        Long filterCategoryId = filterCategory != null ? filterCategory.id() : null;
        List<Transaction> transactions = (from == null && to == null)
                ? transactionRepository.findAll()
                : transactionRepository.findBetween(from, to);

        return transactions.stream()
                .filter(tx -> filterCategoryId == null || tx.category().id().equals(filterCategoryId))
                .filter(tx -> type == null || tx.type() == type)
                .sorted(Comparator.comparing(Transaction::date)
                        .thenComparing(Transaction::id)
                        .reversed())
                .toList();
    }

    public void deleteTransaction(Long id) {
        if (id == null || id <= 0) {
            throw new ValidationException("ID операции должен быть положительным числом");
        }
        if (!transactionRepository.deleteById(id)) {
            throw new EntityNotFoundException("Операция с id=" + id + " не найдена");
        }
    }
}
