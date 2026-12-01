package io.github.red9xela.tracker.service;

import io.github.red9xela.tracker.exception.EntityNotFoundException;
import io.github.red9xela.tracker.exception.ValidationException;
import io.github.red9xela.tracker.model.Category;
import io.github.red9xela.tracker.model.Transaction;
import io.github.red9xela.tracker.model.TransactionType;
import io.github.red9xela.tracker.repository.InMemoryCategoryRepository;
import io.github.red9xela.tracker.repository.InMemoryTransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransactionServiceTest {

    private TransactionService service;

    @BeforeEach
    void setUp() {
        service = new TransactionService(
                new InMemoryCategoryRepository(),
                new InMemoryTransactionRepository()
        );
    }

    @Test
    void addCategory_shouldSaveAndTrimName() {
        Category saved = service.addCategory("  Еда  ");

        assertNotNull(saved.id());
        assertEquals("Еда", saved.name());
        assertEquals(1, service.getAllCategories().size());
    }

    @Test
    void addCategory_shouldThrowValidationException_whenNameIsBlank() {
        assertThrows(ValidationException.class, () -> service.addCategory("   "));
        assertThrows(ValidationException.class, () -> service.addCategory(null));
    }

    @Test
    void addCategory_shouldThrowValidationException_whenCategoryAlreadyExistsIgnoreCase() {
        service.addCategory("Транспорт");

        assertThrows(ValidationException.class, () -> service.addCategory("транспорт"));
    }

    @Test
    void addTransaction_shouldSaveValidTransaction() {
        service.addCategory("Еда");

        Transaction saved = service.addTransaction(
                TransactionType.EXPENSE,
                new BigDecimal("450.50"),
                "еда",
                LocalDate.of(2026, 11, 20),
                "   "
        );

        assertNotNull(saved.id());
        assertEquals(TransactionType.EXPENSE, saved.type());
        assertEquals(0, new BigDecimal("450.50").compareTo(saved.amount()));
        assertEquals("Еда", saved.category().name());
        assertNull(saved.description());
    }

    @Test
    void addTransaction_shouldThrowValidationException_whenAmountIsZeroOrNegative() {
        service.addCategory("Еда");
        LocalDate date = LocalDate.of(2026, 11, 20);

        assertThrows(ValidationException.class, () ->
                service.addTransaction(TransactionType.EXPENSE, BigDecimal.ZERO, "Еда", date, null));
        assertThrows(ValidationException.class, () ->
                service.addTransaction(TransactionType.EXPENSE, new BigDecimal("-100"), "Еда", date, null));
    }

    @Test
    void addTransaction_shouldThrowValidationException_whenAmountHasMoreThanTwoDecimalPlaces() {
        service.addCategory("Еда");
        LocalDate date = LocalDate.of(2026, 11, 20);

        assertThrows(ValidationException.class, () ->
                service.addTransaction(TransactionType.EXPENSE, new BigDecimal("10.555"), "Еда", date, null));
    }

    @Test
    void addTransaction_shouldNormalizeAmountScaleToTwoDecimalPlaces() {
        service.addCategory("Еда");

        Transaction saved = service.addTransaction(
                TransactionType.EXPENSE,
                new BigDecimal("10.500"),
                "Еда",
                LocalDate.of(2026, 11, 20),
                null
        );

        assertEquals(new BigDecimal("10.50"), saved.amount());
    }

    @Test
    void addTransaction_shouldThrowValidationException_whenCategoryIsBlank() {
        LocalDate date = LocalDate.of(2026, 11, 20);

        assertThrows(ValidationException.class, () ->
                service.addTransaction(TransactionType.EXPENSE, new BigDecimal("100"), " ", date, null));
        assertThrows(ValidationException.class, () ->
                service.addTransaction(TransactionType.EXPENSE, new BigDecimal("100"), null, date, null));
    }

    @Test
    void addTransaction_shouldThrowEntityNotFoundException_whenCategoryDoesNotExist() {
        LocalDate date = LocalDate.of(2026, 11, 20);

        assertThrows(EntityNotFoundException.class, () ->
                service.addTransaction(TransactionType.EXPENSE, new BigDecimal("100"), "Путешествия", date, null));
    }

    @Test
    void findTransactions_shouldFilterByPeriodCategoryAndType() {
        service.addCategory("Еда");
        service.addCategory("Зарплата");

        service.addTransaction(TransactionType.EXPENSE, new BigDecimal("300"), "Еда", LocalDate.of(2026, 11, 1), "Кофе");
        Transaction target = service.addTransaction(TransactionType.EXPENSE, new BigDecimal("1200"), "Еда", LocalDate.of(2026, 11, 15), "Ужин");
        service.addTransaction(TransactionType.INCOME, new BigDecimal("50000"), "Зарплата", LocalDate.of(2026, 11, 15), "Аванс");
        service.addTransaction(TransactionType.EXPENSE, new BigDecimal("500"), "Еда", LocalDate.of(2026, 11, 30), "Обед");

        List<Transaction> result = service.findTransactions(
                LocalDate.of(2026, 11, 10),
                LocalDate.of(2026, 11, 20),
                "еда",
                TransactionType.EXPENSE
        );

        assertEquals(List.of(target), result);
    }

    @Test
    void findTransactions_shouldIncludeBoundaryDates() {
        service.addCategory("Еда");

        Transaction onStart = service.addTransaction(TransactionType.EXPENSE, new BigDecimal("100"), "Еда", LocalDate.of(2026, 11, 10), null);
        Transaction onEnd = service.addTransaction(TransactionType.EXPENSE, new BigDecimal("200"), "Еда", LocalDate.of(2026, 11, 20), null);
        service.addTransaction(TransactionType.EXPENSE, new BigDecimal("300"), "Еда", LocalDate.of(2026, 11, 9), null);
        service.addTransaction(TransactionType.EXPENSE, new BigDecimal("400"), "Еда", LocalDate.of(2026, 11, 21), null);

        List<Transaction> result = service.findTransactions(
                LocalDate.of(2026, 11, 10),
                LocalDate.of(2026, 11, 20),
                null,
                null
        );

        assertEquals(List.of(onEnd, onStart), result);
    }

    @Test
    void findTransactions_shouldThrowValidationException_whenFromDateIsAfterToDate() {
        assertThrows(ValidationException.class, () ->
                service.findTransactions(
                        LocalDate.of(2026, 11, 20),
                        LocalDate.of(2026, 11, 10),
                        null,
                        null
                ));
    }

    @Test
    void deleteTransaction_shouldRemoveExistingTransaction() {
        service.addCategory("Еда");
        Transaction saved = service.addTransaction(
                TransactionType.EXPENSE,
                new BigDecimal("250"),
                "Еда",
                LocalDate.of(2026, 11, 10),
                "Завтрак"
        );

        service.deleteTransaction(saved.id());

        assertTrue(service.findTransactions(null, null, null, null).isEmpty());
    }

    @Test
    void deleteTransaction_shouldThrowEntityNotFoundException_whenIdDoesNotExist() {
        assertThrows(EntityNotFoundException.class, () -> service.deleteTransaction(999L));
    }
}
