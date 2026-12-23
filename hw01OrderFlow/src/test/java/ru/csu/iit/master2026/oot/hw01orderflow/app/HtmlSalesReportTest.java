package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;
import static org.junit.jupiter.api.Assertions.assertEquals;

class HtmlSalesReportTest {


    private final Customer anna = new Customer(
            new CustomerId("c-1"),
            "Анна",
            new Email("anna@example.ru"),
            "+79000000001"
    );

    @Test
    void rendersHtmlTableWithThreeOrders() {

        OrderRepository repo = new InMemoryOrderRepository();

        Order paid = Order.builder()
                .customer(anna).item("Ноутбук", 1, Money.rubles(64990))
                .delivery(new ExpressDelivery())
                .build(new OrderId("ORD-1"));
        paid.pay();

        Order newOrder = Order.builder()
                .customer(anna).item("Кружка", 1, Money.rubles(350))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-2"));

        Order shipped = Order.builder()
                .customer(anna).item("Кружка", 2, Money.rubles(350))
                .delivery(new Pickup())
                .build(new OrderId("ORD-3"));
        shipped.pay();
        shipped.ship();

        repo.save(paid);
        repo.save(newOrder);
        repo.save(shipped);

        HtmlSalesReport report = new HtmlSalesReport(repo);


        String actual = report.render();


        String expected = """
                <table>
                <tr><th>id</th><th>status</th><th>total</th></tr>
                <tr><td>ORD-1</td><td>PAID</td><td>65490.00 руб.</td></tr>
                <tr><td>ORD-2</td><td>NEW</td><td>650.00 руб.</td></tr>
                <tr><td>ORD-3</td><td>SHIPPED</td><td>700.00 руб.</td></tr>
                <tr><td colspan="2">Заказов: 3, экспресс: 1, крупнейший: ORD-1</td><td>66190.00 руб.</td></tr>
                </table>
                """;
        assertEquals(expected, actual);
    }

    @Test
    void rendersEmptyTableWhenNoOrders() {
        OrderRepository emptyRepo = new InMemoryOrderRepository();
        HtmlSalesReport report = new HtmlSalesReport(emptyRepo);

        String actual = report.render();

        String expected = """
                <table>
                <tr><th>id</th><th>status</th><th>total</th></tr>
                <tr><td colspan="2">Заказов: 0, экспресс: 0, крупнейший: —</td><td>0.00 руб.</td></tr>
                </table>
                """;
        assertEquals(expected, actual);
    }
}
