package ru.csu.iit.master2026.oot.class07orderflow.infra;

import ru.csu.iit.master2026.oot.class07orderflow.app.OrderRepository;
import ru.csu.iit.master2026.oot.class07orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.class07orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.class07orderflow.domain.DeliveryTariff;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Email;
import ru.csu.iit.master2026.oot.class07orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Money;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Order;
import ru.csu.iit.master2026.oot.class07orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.class07orderflow.domain.OrderItem;
import ru.csu.iit.master2026.oot.class07orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Promo;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Адаптер порта {@link OrderRepository} для реляционной базы. Знает только JDBC:
 * драйвер — H2 или другой — приходит с classpath по URL. Сценарии об этом классе не знают.
 *
 * <p>Заказ в базе — две таблицы: orders и order_items. Обратно заказ собирается тем же
 * {@link Order.Builder}, что и в сценариях, поэтому инварианты проверяются и при чтении из базы.
 */
public final class JdbcOrderRepository implements OrderRepository {

    /** Тариф — класс без полей, в базе — код. Новый тариф без кода сохранить нельзя. */
    private static final Map<DeliveryTariff, String> TARIFF_CODES = Map.of(
            new CourierDelivery(), "COURIER",
            new ExpressDelivery(), "EXPRESS",
            new Pickup(), "PICKUP");
    private static final Map<String, DeliveryTariff> TARIFFS = TARIFF_CODES.entrySet().stream()
            .collect(Collectors.toMap(Map.Entry::getValue, Map.Entry::getKey));

    private final String url;

    public JdbcOrderRepository(String url) {
        this.url = url;
        createSchema();
    }

    @Override
    public OrderId nextId() {
        try (Connection connection = connect();
             PreparedStatement next = connection.prepareStatement("SELECT NEXT VALUE FOR order_seq");
             ResultSet row = next.executeQuery()) {
            row.next();
            return new OrderId("ORD-" + row.getLong(1));
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    /** После создания у заказа меняется только статус: есть строка — обновляем статус, нет — вставляем заказ. */
    @Override
    public void save(Order order) {
        try (Connection connection = connect()) {
            connection.setAutoCommit(false);
            if (!updateStatus(connection, order)) {
                insert(connection, order);
            }
            connection.commit();
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    @Override
    public Optional<Order> find(OrderId id) {
        return select("SELECT * FROM orders WHERE id = ?", id.value()).stream().findFirst();
    }

    @Override
    public List<Order> findAll() {
        return select("SELECT * FROM orders ORDER BY row_no");
    }

    private boolean updateStatus(Connection connection, Order order) throws SQLException {
        try (PreparedStatement update = connection.prepareStatement(
                "UPDATE orders SET status = ? WHERE id = ?")) {
            update.setString(1, order.status().name());
            update.setString(2, order.id().value());
            return update.executeUpdate() == 1;
        }
    }

    private void insert(Connection connection, Order order) throws SQLException {
        String tariff = TARIFF_CODES.get(order.delivery());
        if (tariff == null) {
            throw new IllegalArgumentException("Тариф не сохраняется в базе: " + order.delivery());
        }
        try (PreparedStatement insert = connection.prepareStatement("""
                INSERT INTO orders (id, customer_id, customer_name, customer_email, customer_phone,
                                    delivery, promo, insured, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""")) {
            Customer customer = order.customer();
            insert.setString(1, order.id().value());
            insert.setString(2, customer.id().value());
            insert.setString(3, customer.name());
            insert.setString(4, customer.email().value());
            insert.setString(5, customer.phone());
            insert.setString(6, tariff);
            insert.setString(7, order.promo().name());
            insert.setBoolean(8, order.insured());
            insert.setString(9, order.status().name());
            insert.executeUpdate();
        }
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO order_items (order_id, line, sku, quantity, price_kopecks) VALUES (?, ?, ?, ?, ?)")) {
            int line = 0;
            for (OrderItem item : order) {
                insert.setString(1, order.id().value());
                insert.setInt(2, ++line);
                insert.setString(3, item.sku());
                insert.setInt(4, item.quantity());
                insert.setLong(5, item.price().kopecks());
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    private List<Order> select(String sql, String... parameters) {
        try (Connection connection = connect();
             PreparedStatement select = connection.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) {
                select.setString(i + 1, parameters[i]);
            }
            List<Order> result = new ArrayList<>();
            try (ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    result.add(restore(rows, items(connection, rows.getString("id"))));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    private List<OrderItem> items(Connection connection, String orderId) throws SQLException {
        try (PreparedStatement select = connection.prepareStatement(
                "SELECT sku, quantity, price_kopecks FROM order_items WHERE order_id = ? ORDER BY line")) {
            select.setString(1, orderId);
            List<OrderItem> items = new ArrayList<>();
            try (ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    items.add(new OrderItem(rows.getString("sku"), rows.getInt("quantity"),
                            new Money(rows.getLong("price_kopecks"))));
                }
            }
            return items;
        }
    }

    private static Order restore(ResultSet row, List<OrderItem> items) throws SQLException {
        Order.Builder draft = Order.builder()
                .customer(new Customer(new CustomerId(row.getString("customer_id")), row.getString("customer_name"),
                        new Email(row.getString("customer_email")), row.getString("customer_phone")))
                .items(items)
                .delivery(TARIFFS.get(row.getString("delivery")))
                .promo(Promo.valueOf(row.getString("promo")));
        if (row.getBoolean("insured")) {
            draft.insured();
        }
        Order order = draft.build(new OrderId(row.getString("id")));
        replay(order, OrderStatus.valueOf(row.getString("status")));
        return order;
    }

    /**
     * Статус в заказ попадает только через переходы — так его охраняет «Состояние».
     * В базе лежит итог, путь к нему проигрываем заново от NEW.
     */
    private static void replay(Order order, OrderStatus status) {
        switch (status) {
            case NEW -> {
            }
            case PAID -> order.pay();
            case SHIPPED -> {
                order.pay();
                order.ship();
            }
            case CANCELLED -> order.cancel();
        }
    }

    private void createSchema() {
        try (Connection connection = connect();
             Statement schema = connection.createStatement()) {
            schema.execute("CREATE SEQUENCE IF NOT EXISTS order_seq START WITH 1");
            schema.execute("""
                     CREATE TABLE IF NOT EXISTS orders (
                         row_no         BIGINT GENERATED BY DEFAULT AS IDENTITY,
                         id             VARCHAR(20)  PRIMARY KEY,
                         customer_id    VARCHAR(50)  NOT NULL,
                         customer_name  VARCHAR(100) NOT NULL,
                         customer_email VARCHAR(100) NOT NULL,
                         customer_phone VARCHAR(20)  NOT NULL,
                         delivery       VARCHAR(20)  NOT NULL,
                         promo          VARCHAR(20)  NOT NULL,
                         insured        BOOLEAN      NOT NULL,
                         status         VARCHAR(20)  NOT NULL)""");
            schema.execute("""
                     CREATE TABLE IF NOT EXISTS order_items (
                         order_id      VARCHAR(20)  NOT NULL REFERENCES orders (id),
                         line          INT          NOT NULL,
                         sku           VARCHAR(100) NOT NULL,
                         quantity      INT          NOT NULL,
                         price_kopecks BIGINT       NOT NULL,
                         PRIMARY KEY (order_id, line))""");
        } catch (SQLException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }
}
