package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;
import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

public class HtmlSalesReportTest {
    private final Customer anna = new Customer(
            new CustomerId("c-1"),
            "Анна",
            new Email("anna@example.ru"),
            "+78005553535"
    );

    @Test
    void html_отчёт_содержит_заказы_и_итоги() {
        InMemoryOrderRepository repository = new InMemoryOrderRepository();
        PlaceOrder placeOrder = new PlaceOrder(repository, new RecordingNotifier());

        Order paid = placeOrder.place(Order.builder()
                .customer(anna)
                .item("Ноутбук", 1, rubles(64990))
                .delivery(new ExpressDelivery()));
        paid.pay();

        placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new CourierDelivery()));

        Order shipped = placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 2, rubles(350))
                .delivery(new Pickup()));
        shipped.pay();
        shipped.ship();

        String expected = """
                <table>
                <tr><th>id</th><th>status</th><th>total</th></tr>
                <tr><td>ORD-1</td><td>PAID</td><td>65490.00 руб.</td></tr>
                <tr><td>ORD-2</td><td>NEW</td><td>650.00 руб.</td></tr>
                <tr><td>ORD-3</td><td>SHIPPED</td><td>700.00 руб.</td></tr>
                <tr><td colspan="2">Заказов: 3, экспресс: 1, крупнейший: ORD-1</td><td>66190.00 руб.</td></tr>
                </table>
                """;

        HtmlSalesReport report = new HtmlSalesReport(repository);

        assertThat(report.render()).isEqualTo(expected);
        assertThat(report.render()).isEqualTo(expected);
    }

    @Test
    void html_отчёт_для_пустого_хранилища() {
        InMemoryOrderRepository repository = new InMemoryOrderRepository();

        String expected = """
                <table>
                <tr><th>id</th><th>status</th><th>total</th></tr>
                <tr><td colspan="2">Заказов: 0, экспресс: 0, крупнейший: —</td><td>0.00 руб.</td></tr>
                </table>
                """;

        assertThat(new HtmlSalesReport(repository).render()).isEqualTo(expected);
    }
}
