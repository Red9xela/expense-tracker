package io.github.red9xela.tracker.repository;

import io.github.red9xela.tracker.config.DatabaseConfig;
import io.github.red9xela.tracker.exception.DataAccessException;
import io.github.red9xela.tracker.model.Category;
import io.github.red9xela.tracker.model.Transaction;
import io.github.red9xela.tracker.model.TransactionType;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class JdbcTransactionRepository implements TransactionRepository {

    private static final String INSERT_SQL = """
            INSERT INTO transactions (type, amount, category_id, tx_date, description)
            VALUES (?, ?, ?, ?, ?)
            """;

    private static final String SELECT_BASE = """
            SELECT t.id, t.type, t.amount, t.tx_date, t.description,
                   c.id AS category_id, c.name AS category_name
            FROM transactions t
            JOIN categories c ON t.category_id = c.id
            """;

    private static final String FIND_BY_ID_SQL = SELECT_BASE + " WHERE t.id = ?";
    private static final String FIND_ALL_SQL = SELECT_BASE + " ORDER BY t.tx_date DESC, t.id DESC";
    private static final String DELETE_BY_ID_SQL = "DELETE FROM transactions WHERE id = ?";

    private final DatabaseConfig databaseConfig;

    public JdbcTransactionRepository(DatabaseConfig databaseConfig) {
        this.databaseConfig = Objects.requireNonNull(databaseConfig, "databaseConfig must not be null");
    }

    @Override
    public Transaction save(Transaction transaction) {
        if (transaction.category().id() == null) {
            throw new IllegalArgumentException("Category must have an id before saving transaction");
        }
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, transaction.type().name());
            stmt.setBigDecimal(2, transaction.amount());
            stmt.setLong(3, transaction.category().id());
            stmt.setDate(4, Date.valueOf(transaction.date()));
            if (transaction.description() == null) {
                stmt.setNull(5, Types.VARCHAR);
            } else {
                stmt.setString(5, transaction.description());
            }

            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return transaction.withId(keys.getLong(1));
                }
                throw new SQLException("Не удалось получить сгенерированный id для операции");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка при сохранении операции", e);
        }
    }

    @Override
    public Optional<Transaction> findById(Long id) {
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
            throw new DataAccessException("Ошибка при поиске операции по id=" + id, e);
        }
    }

    @Override
    public List<Transaction> findAll() {
        List<Transaction> transactions = new ArrayList<>();
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(FIND_ALL_SQL);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                transactions.add(mapRow(rs));
            }
            return List.copyOf(transactions);
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка при получении списка операций", e);
        }
    }

    @Override
    public boolean deleteById(Long id) {
        if (id == null) {
            return false;
        }
        try (Connection conn = databaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(DELETE_BY_ID_SQL)) {

            stmt.setLong(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка при удалении операции с id=" + id, e);
        }
    }

    private Transaction mapRow(ResultSet rs) throws SQLException {
        Category category = new Category(
                rs.getLong("category_id"),
                rs.getString("category_name")
        );
        return new Transaction(
                rs.getLong("id"),
                TransactionType.valueOf(rs.getString("type")),
                rs.getBigDecimal("amount"),
                category,
                rs.getDate("tx_date").toLocalDate(),
                rs.getString("description")
        );
    }
}
