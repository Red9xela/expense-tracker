package io.github.red9xela.tracker;

import io.github.red9xela.tracker.repository.CategoryRepository;
import io.github.red9xela.tracker.repository.InMemoryCategoryRepository;
import io.github.red9xela.tracker.repository.InMemoryTransactionRepository;
import io.github.red9xela.tracker.repository.TransactionRepository;
import io.github.red9xela.tracker.service.TransactionService;
import io.github.red9xela.tracker.ui.ConsoleMenu;

public class Main {

    public static void main(String[] args) {
        CategoryRepository categoryRepository = new InMemoryCategoryRepository();
        TransactionRepository transactionRepository = new InMemoryTransactionRepository();
        TransactionService transactionService = new TransactionService(categoryRepository, transactionRepository);

        ConsoleMenu menu = new ConsoleMenu(transactionService);
        menu.start();
    }
}
