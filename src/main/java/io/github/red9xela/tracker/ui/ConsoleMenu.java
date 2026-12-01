package io.github.red9xela.tracker.ui;

import io.github.red9xela.tracker.exception.DataAccessException;
import io.github.red9xela.tracker.exception.EntityNotFoundException;
import io.github.red9xela.tracker.exception.ValidationException;
import io.github.red9xela.tracker.model.Category;
import io.github.red9xela.tracker.model.Transaction;
import io.github.red9xela.tracker.model.TransactionType;
import io.github.red9xela.tracker.service.ReportService;
import io.github.red9xela.tracker.service.TransactionService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Scanner;
import java.util.stream.Collectors;

public class ConsoleMenu {

    private final TransactionService transactionService;
    private final ReportService reportService;
    private final Scanner scanner;

    public ConsoleMenu(TransactionService transactionService, ReportService reportService) {
        this(transactionService, reportService, new Scanner(System.in));
    }

    public ConsoleMenu(
            TransactionService transactionService,
            ReportService reportService,
            Scanner scanner
    ) {
        this.transactionService = Objects.requireNonNull(transactionService, "transactionService must not be null");
        this.reportService = Objects.requireNonNull(reportService, "reportService must not be null");
        this.scanner = Objects.requireNonNull(scanner, "scanner must not be null");
    }

    public void start() {
        boolean running = true;
        while (running) {
            printMenu();
            if (!scanner.hasNextLine()) {
                break;
            }
            String choice = scanner.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> handleAddCategory();
                    case "2" -> handleAddTransaction();
                    case "3" -> handleShowTransactions();
                    case "4" -> handleDeleteTransaction();
                    case "5" -> handleTotalBalance();
                    case "6" -> handleExpensesByCategory();
                    case "7" -> handleTop5Expenses();
                    case "8" -> {
                        System.out.println("До свидания!");
                        running = false;
                    }
                    default -> System.out.println("Неизвестная команда. Выберите пункт от 1 до 8.");
                }
            } catch (ValidationException | EntityNotFoundException e) {
                System.out.println("Ошибка: " + e.getMessage());
            } catch (DataAccessException e) {
                System.err.println("Ошибка базы данных: " + e.getMessage());
            } catch (RuntimeException e) {
                System.err.println("Непредвиденная ошибка: " + e.getMessage());
            }
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println("=== Трекер расходов и доходов ===");
        System.out.println("1. Добавить категорию");
        System.out.println("2. Добавить операцию");
        System.out.println("3. Показать операции (с фильтрами)");
        System.out.println("4. Удалить операцию по id");
        System.out.println("5. Отчёт: итоговый баланс");
        System.out.println("6. Отчёт: расходы по категориям за месяц");
        System.out.println("7. Отчёт: топ-5 самых крупных расходов за период");
        System.out.println("8. Выход");
        System.out.print("Выберите действие: ");
    }

    private void handleAddCategory() {
        System.out.print("Введите название категории: ");
        String name = scanner.nextLine();
        Category category = transactionService.addCategory(name);
        System.out.println("Категория добавлена: " + category.name() + " (id=" + category.id() + ")");
    }

    private void handleAddTransaction() {
        List<Category> categories = transactionService.getAllCategories();
        if (categories.isEmpty()) {
            System.out.println("Категорий пока нет. Сначала добавьте категорию (пункт 1).");
            return;
        }

        String availableCategories = categories.stream()
                .map(Category::name)
                .collect(Collectors.joining(", "));
        System.out.println("Доступные категории: " + availableCategories);

        System.out.print("Тип операции (1 - Доход, 2 - Расход): ");
        TransactionType type = parseTransactionType(scanner.nextLine(), false);

        System.out.print("Сумма: ");
        BigDecimal amount = parseAmount(scanner.nextLine());

        System.out.print("Категория: ");
        String categoryName = scanner.nextLine();

        System.out.print("Дата (ГГГГ-ММ-ДД, Enter — сегодня): ");
        LocalDate parsedDate = parseDate(scanner.nextLine(), true);
        LocalDate date = parsedDate != null ? parsedDate : LocalDate.now();

        System.out.print("Описание (необязательно): ");
        String description = scanner.nextLine();

        Transaction saved = transactionService.addTransaction(type, amount, categoryName, date, description);
        System.out.println("Операция добавлена (id=" + saved.id() + ").");
    }

    private void handleShowTransactions() {
        System.out.print("Дата с (ГГГГ-ММ-ДД, Enter — без ограничения): ");
        LocalDate from = parseDate(scanner.nextLine(), true);

        System.out.print("Дата по (ГГГГ-ММ-ДД, Enter — без ограничения): ");
        LocalDate to = parseDate(scanner.nextLine(), true);

        System.out.print("Категория (Enter — все): ");
        String categoryName = scanner.nextLine();

        System.out.print("Тип (1 - Доход, 2 - Расход, Enter — все): ");
        TransactionType type = parseTransactionType(scanner.nextLine(), true);

        List<Transaction> transactions = transactionService.findTransactions(from, to, categoryName, type);
        if (transactions.isEmpty()) {
            System.out.println("Операции не найдены.");
            return;
        }

        System.out.println("Найденные операции:");
        for (Transaction tx : transactions) {
            System.out.println(formatTransaction(tx));
        }
    }

    private void handleDeleteTransaction() {
        System.out.print("Введите ID операции для удаления: ");
        Long id = parseId(scanner.nextLine());
        transactionService.deleteTransaction(id);
        System.out.println("Операция с id=" + id + " удалена.");
    }

    private void handleTotalBalance() {
        BigDecimal balance = reportService.getTotalBalance();
        System.out.println("Итоговый баланс: " + balance.toPlainString());
    }

    private void handleExpensesByCategory() {
        System.out.print("Введите месяц (ГГГГ-ММ, Enter — текущий): ");
        YearMonth month = parseYearMonth(scanner.nextLine());

        Map<String, BigDecimal> expenses = reportService.getExpensesByCategory(month);
        if (expenses.isEmpty()) {
            System.out.println("Расходов за " + month + " не найдено.");
            return;
        }

        System.out.println("Расходы по категориям за " + month + ":");
        expenses.forEach((category, total) ->
                System.out.printf("- %s: %s%n", category, total.toPlainString()));
    }

    private void handleTop5Expenses() {
        System.out.print("Дата с (ГГГГ-ММ-ДД, Enter — без ограничения): ");
        LocalDate from = parseDate(scanner.nextLine(), true);

        System.out.print("Дата по (ГГГГ-ММ-ДД, Enter — без ограничения): ");
        LocalDate to = parseDate(scanner.nextLine(), true);

        List<Transaction> top5 = reportService.getTop5Expenses(from, to);
        if (top5.isEmpty()) {
            System.out.println("Расходы за указанный период не найдены.");
            return;
        }

        System.out.println("Топ-" + top5.size() + " самых крупных расходов:");
        for (int i = 0; i < top5.size(); i++) {
            System.out.printf("%d. %s%n", i + 1, formatTransaction(top5.get(i)));
        }
    }

    private String formatTransaction(Transaction tx) {
        String desc = tx.description() != null ? tx.description() : "—";
        return String.format("#%d | %s | %s | %s | %s | %s",
                tx.id(),
                tx.date(),
                tx.type().getDisplayName(),
                tx.category().name(),
                tx.amount().toPlainString(),
                desc);
    }

    private TransactionType parseTransactionType(String raw, boolean allowBlank) {
        String trimmed = raw.trim();
        if (allowBlank && trimmed.isEmpty()) {
            return null;
        }
        return switch (trimmed.toUpperCase()) {
            case "1", "INCOME", "ДОХОД" -> TransactionType.INCOME;
            case "2", "EXPENSE", "РАСХОД" -> TransactionType.EXPENSE;
            default -> throw new ValidationException("Неверный тип операции. Введите 1 (Доход) или 2 (Расход)");
        };
    }

    private BigDecimal parseAmount(String raw) {
        String normalized = raw.trim().replace(',', '.');
        if (normalized.isEmpty()) {
            throw new ValidationException("Сумма не может быть пустой");
        }
        try {
            BigDecimal amount = new BigDecimal(normalized);
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                throw new ValidationException("Сумма операции должна быть больше нуля");
            }
            if (amount.stripTrailingZeros().scale() > 2) {
                throw new ValidationException("Сумма не может содержать больше двух знаков после запятой");
            }
            return amount;
        } catch (NumberFormatException e) {
            throw new ValidationException("Неверный формат суммы. Пример: 250.50");
        }
    }

    private LocalDate parseDate(String raw, boolean allowBlank) {
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            if (allowBlank) {
                return null;
            }
            throw new ValidationException("Дата не может быть пустой");
        }
        try {
            return LocalDate.parse(trimmed);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Неверный формат даты. Используйте ГГГГ-ММ-ДД, например 2026-11-30");
        }
    }

    private YearMonth parseYearMonth(String raw) {
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return YearMonth.now();
        }
        try {
            return YearMonth.parse(trimmed);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Неверный формат месяца. Используйте ГГГГ-ММ, например 2026-11");
        }
    }

    private Long parseId(String raw) {
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            throw new ValidationException("ID не может быть пустым");
        }
        try {
            return Long.parseLong(trimmed);
        } catch (NumberFormatException e) {
            throw new ValidationException("ID должен быть целым числом");
        }
    }
}
