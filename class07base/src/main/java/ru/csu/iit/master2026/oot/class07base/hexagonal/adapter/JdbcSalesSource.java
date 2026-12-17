package ru.csu.iit.master2026.oot.class07base.hexagonal.adapter;

import ru.csu.iit.master2026.oot.class07base.hexagonal.core.Sale;
import ru.csu.iit.master2026.oot.class07base.hexagonal.core.SalesSource;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Ведомый адаптер порта: продажи из таблицы sales. Бывший JdbcSalesDao, но теперь он зависит
 * от ядра — реализует его порт и строит его {@link Sale}. Ядро про этот класс не знает.
 */
public class JdbcSalesSource implements SalesSource {

    private final String url;

    public JdbcSalesSource(String url) {
        this.url = url;
    }

    public void createTable() {
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement create = connection.prepareStatement(
                     "CREATE TABLE sales (customer VARCHAR(100) NOT NULL, kopecks BIGINT NOT NULL)")) {
            create.execute();
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    public void add(Sale sale) {
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement insert = connection.prepareStatement(
                     "INSERT INTO sales (customer, kopecks) VALUES (?, ?)")) {
            insert.setString(1, sale.customer());
            insert.setLong(2, sale.kopecks());
            insert.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    @Override
    public List<Sale> all() {
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement select = connection.prepareStatement("SELECT customer, kopecks FROM sales");
             ResultSet rows = select.executeQuery()) {
            List<Sale> result = new ArrayList<>();
            while (rows.next()) {
                result.add(new Sale(rows.getString("customer"), rows.getLong("kopecks")));
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }
}
