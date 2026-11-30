package io.github.red9xela.tracker.repository;

import io.github.red9xela.tracker.model.Category;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository {

    Category save(Category category);

    Optional<Category> findById(Long id);

    Optional<Category> findByNameIgnoreCase(String name);

    List<Category> findAll();
}
