package io.github.red9xela.tracker;

import io.github.red9xela.tracker.config.DatabaseConfig;
import io.github.red9xela.tracker.repository.CategoryRepository;
import io.github.red9xela.tracker.repository.JdbcCategoryRepository;
import io.github.red9xela.tracker.repository.JdbcTransactionRepository;
import io.github.red9xela.tracker.repository.TransactionRepository;
import io.github.red9xela.tracker.service.ReportService;
import io.github.red9xela.tracker.service.TransactionService;
import io.github.red9xela.tracker.ui.ConsoleMenu;

import java.sql.Connection;
import java.sql.SQLException;

public class Main {

    public static void main(String[] args) {
        DatabaseConfig databaseConfig = DatabaseConfig.fromEnv();
        if (!isDatabaseReachable(databaseConfig)) {
            return;
        }

        CategoryRepository categoryRepository = new JdbcCategoryRepository(databaseConfig);
        TransactionRepository transactionRepository = new JdbcTransactionRepository(databaseConfig);
        TransactionService transactionService = new TransactionService(categoryRepository, transactionRepository);
        ReportService reportService = new ReportService(transactionRepository);

        ConsoleMenu menu = new ConsoleMenu(transactionService, reportService);
        menu.start();
    }

    private static boolean isDatabaseReachable(DatabaseConfig databaseConfig) {
        try (Connection ignored = databaseConfig.getConnection()) {
            return true;
        } catch (SQLException e) {
            System.err.println("Не удалось подключиться к PostgreSQL: " + e.getMessage());
            System.err.println("Убедитесь, что контейнер запущен командой: docker compose up -d");
            return false;
        }
    }
}
