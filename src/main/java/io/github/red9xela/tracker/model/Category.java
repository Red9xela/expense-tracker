package io.github.red9xela.tracker.model;

import java.util.Objects;

public record Category(Long id, String name) {

    public Category {
        Objects.requireNonNull(name, "Category name must not be null");
    }

    public Category(String name) {
        this(null, name);
    }

    public Category withId(Long id) {
        return new Category(id, name);
    }
}
