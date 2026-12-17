package ru.csu.iit.master2026.oot.class07base.layers.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Слой доступа к данным: продажи в таблице sales. Нижний слой — на нём стоит всё остальное. */
public class JdbcSalesDao {

    private final String url;

    public JdbcSalesDao(String url) {
        this.url = url;
    }

    public void createTable() {
        execute("CREATE TABLE sales (customer VARCHAR(100) NOT NULL, kopecks BIGINT NOT NULL)");
    }

    public void insert(String customer, long kopecks) {
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement insert = connection.prepareStatement(
                     "INSERT INTO sales (customer, kopecks) VALUES (?, ?)")) {
            insert.setString(1, customer);
            insert.setLong(2, kopecks);
            insert.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    public List<SaleRow> findAll() {
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement select = connection.prepareStatement("SELECT customer, kopecks FROM sales");
             ResultSet rows = select.executeQuery()) {
            List<SaleRow> result = new ArrayList<>();
            while (rows.next()) {
                result.add(new SaleRow(rows.getString("customer"), rows.getLong("kopecks")));
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    private void execute(String sql) {
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.execute();
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }
}
