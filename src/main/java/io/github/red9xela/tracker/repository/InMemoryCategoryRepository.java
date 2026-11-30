package io.github.red9xela.tracker.repository;

import io.github.red9xela.tracker.model.Category;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryCategoryRepository implements CategoryRepository {

    private final Map<Long, Category> storage = new LinkedHashMap<>();
    private long nextId = 1L;

    @Override
    public Category save(Category category) {
        if (category.id() == null) {
            Category saved = category.withId(nextId++);
            storage.put(saved.id(), saved);
            return saved;
        }
        storage.put(category.id(), category);
        return category;
    }

    @Override
    public Optional<Category> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public Optional<Category> findByNameIgnoreCase(String name) {
        if (name == null) {
            return Optional.empty();
        }
        return storage.values().stream()
                .filter(category -> category.name().equalsIgnoreCase(name))
                .findFirst();
    }

    @Override
    public List<Category> findAll() {
        return List.copyOf(storage.values());
    }
}
