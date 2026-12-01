package io.github.red9xela.tracker.service;

import io.github.red9xela.tracker.exception.ValidationException;
import io.github.red9xela.tracker.model.Category;
import io.github.red9xela.tracker.model.Transaction;
import io.github.red9xela.tracker.model.TransactionType;
import io.github.red9xela.tracker.repository.InMemoryTransactionRepository;
import io.github.red9xela.tracker.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportServiceTest {

    private TransactionRepository transactionRepository;
    private ReportService reportService;

    private final Category salary = new Category(1L, "Зарплата");
    private final Category food = new Category(2L, "Еда");
    private final Category transport = new Category(3L, "Транспорт");
    private final Category entertainment = new Category(4L, "Развлечения");

    @BeforeEach
    void setUp() {
        transactionRepository = new InMemoryTransactionRepository();
        reportService = new ReportService(transactionRepository);
    }

    @Test
    void getTotalBalance_shouldReturnIncomeMinusExpense() {
        transactionRepository.save(new Transaction(TransactionType.INCOME, new BigDecimal("80000.00"), salary, LocalDate.of(2026, 11, 5), null));
        transactionRepository.save(new Transaction(TransactionType.INCOME, new BigDecimal("20000.00"), salary, LocalDate.of(2026, 11, 20), null));
        transactionRepository.save(new Transaction(TransactionType.EXPENSE, new BigDecimal("1250.50"), food, LocalDate.of(2026, 11, 6), null));
        transactionRepository.save(new Transaction(TransactionType.EXPENSE, new BigDecimal("350.00"), transport, LocalDate.of(2026, 11, 7), null));

        BigDecimal balance = reportService.getTotalBalance();

        assertEquals(0, new BigDecimal("98399.50").compareTo(balance));
    }

    @Test
    void getTotalBalance_shouldReturnZero_whenNoTransactions() {
        assertEquals(0, BigDecimal.ZERO.compareTo(reportService.getTotalBalance()));
    }

    @Test
    void getExpensesByCategory_shouldGroupByMonthAndSortDescending() {
        // Нужный месяц: 2026-11
        transactionRepository.save(new Transaction(TransactionType.EXPENSE, new BigDecimal("1200"), food, LocalDate.of(2026, 11, 2), null));
        transactionRepository.save(new Transaction(TransactionType.EXPENSE, new BigDecimal("800"), food, LocalDate.of(2026, 11, 15), null));
        transactionRepository.save(new Transaction(TransactionType.EXPENSE, new BigDecimal("3500"), entertainment, LocalDate.of(2026, 11, 10), null));
        transactionRepository.save(new Transaction(TransactionType.EXPENSE, new BigDecimal("500"), transport, LocalDate.of(2026, 11, 11), null));
        // Доход в этом же месяце не должен попасть в расходы
        transactionRepository.save(new Transaction(TransactionType.INCOME, new BigDecimal("50000"), salary, LocalDate.of(2026, 11, 1), null));
        // Расход из другого месяца не должен попасть в отчёт
        transactionRepository.save(new Transaction(TransactionType.EXPENSE, new BigDecimal("9999"), food, LocalDate.of(2026, 10, 28), null));

        Map<String, BigDecimal> result = reportService.getExpensesByCategory(YearMonth.of(2026, 11));

        assertEquals(List.of("Развлечения", "Еда", "Транспорт"), List.copyOf(result.keySet()));
        assertEquals(0, new BigDecimal("3500").compareTo(result.get("Развлечения")));
        assertEquals(0, new BigDecimal("2000").compareTo(result.get("Еда")));
        assertEquals(0, new BigDecimal("500").compareTo(result.get("Транспорт")));
    }

    @Test
    void getExpensesByCategory_shouldReturnEmptyMap_whenNoExpensesInMonth() {
        transactionRepository.save(new Transaction(TransactionType.INCOME, new BigDecimal("50000"), salary, LocalDate.of(2026, 11, 1), null));

        Map<String, BigDecimal> result = reportService.getExpensesByCategory(YearMonth.of(2026, 11));

        assertTrue(result.isEmpty());
    }

    @Test
    void getExpensesByCategory_shouldThrowValidationException_whenMonthIsNull() {
        assertThrows(ValidationException.class, () -> reportService.getExpensesByCategory(null));
    }

    @Test
    void getTop5Expenses_shouldReturnTop5OrderedByAmountDescWithinPeriod() {
        transactionRepository.save(new Transaction(TransactionType.EXPENSE, new BigDecimal("300"), food, LocalDate.of(2026, 11, 2), "300"));
        transactionRepository.save(new Transaction(TransactionType.EXPENSE, new BigDecimal("1500"), food, LocalDate.of(2026, 11, 3), "1500"));
        transactionRepository.save(new Transaction(TransactionType.EXPENSE, new BigDecimal("4200"), entertainment, LocalDate.of(2026, 11, 5), "4200"));
        transactionRepository.save(new Transaction(TransactionType.EXPENSE, new BigDecimal("900"), transport, LocalDate.of(2026, 11, 6), "900"));
        transactionRepository.save(new Transaction(TransactionType.EXPENSE, new BigDecimal("2700"), food, LocalDate.of(2026, 11, 8), "2700"));
        transactionRepository.save(new Transaction(TransactionType.EXPENSE, new BigDecimal("1100"), transport, LocalDate.of(2026, 11, 9), "1100"));
        transactionRepository.save(new Transaction(TransactionType.EXPENSE, new BigDecimal("500"), food, LocalDate.of(2026, 11, 10), "500"));
        // Доход и операция вне периода должны быть исключены
        transactionRepository.save(new Transaction(TransactionType.INCOME, new BigDecimal("90000"), salary, LocalDate.of(2026, 11, 5), "salary"));
        transactionRepository.save(new Transaction(TransactionType.EXPENSE, new BigDecimal("99000"), entertainment, LocalDate.of(2026, 10, 31), "out of range"));

        List<Transaction> top5 = reportService.getTop5Expenses(
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30)
        );

        assertEquals(5, top5.size());
        List<BigDecimal> amounts = top5.stream().map(Transaction::amount).toList();
        assertEquals(
                List.of(
                        new BigDecimal("4200"),
                        new BigDecimal("2700"),
                        new BigDecimal("1500"),
                        new BigDecimal("1100"),
                        new BigDecimal("900")
                ),
                amounts
        );
    }

    @Test
    void getTop5Expenses_shouldThrowValidationException_whenFromIsAfterTo() {
        assertThrows(ValidationException.class, () ->
                reportService.getTop5Expenses(LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 10)));
    }
}
