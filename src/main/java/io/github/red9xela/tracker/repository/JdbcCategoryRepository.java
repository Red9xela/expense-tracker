package io.github.red9xela.tracker.repository;

import io.github.red9xela.tracker.config.DatabaseConfig;
import io.github.red9xela.tracker.exception.DataAccessException;
import io.github.red9xela.tracker.model.Category;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class JdbcCategoryRepository implements CategoryRepository {

    private static final String INSERT_SQL = "INSERT INTO categories (name) VALUES (?)";
    private static final String FIND_BY_ID_SQL = "SELECT id, name FROM categories WHERE id = ?";
    private static final String FIND_BY_NAME_SQL = "SELECT id, name FROM categories WHERE LOWER(name) = LOWER(?)";
    private static final String FIND_ALL_SQL = "SELECT id, name FROM categories ORDER BY id";

    private final DatabaseConfig databaseConfig;

    public JdbcCategoryRepository(DatabaseConfig databaseConfig) {
        this.databaseConfig = Objects.requireNonNull(databaseConfig, "databaseConfig must not be null");
    }

    @Override
    public Category save(Category category) {
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, category.name());
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return category.withId(keys.getLong(1));
                }
                throw new SQLException("Не удалось получить сгенерированный id для категории");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка при сохранении категории: " + category.name(), e);
        }
    }

    @Override
    public Optional<Category> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(FIND_BY_ID_SQL)) {

            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка при поиске категории по id=" + id, e);
        }
    }

    @Override
    public Optional<Category> findByNameIgnoreCase(String name) {
        if (name == null) {
            return Optional.empty();
        }
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(FIND_BY_NAME_SQL)) {

            stmt.setString(1, name);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка при поиске категории по имени: " + name, e);
        }
    }

    @Override
    public List<Category> findAll() {
        List<Category> categories = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(FIND_ALL_SQL);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                categories.add(mapRow(rs));
            }
            return List.copyOf(categories);
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка при получении списка категорий", e);
        }
    }

    private Category mapRow(ResultSet rs) throws SQLException {
        return new Category(
                rs.getLong("id"),
                rs.getString("name")
        );
    }
}
