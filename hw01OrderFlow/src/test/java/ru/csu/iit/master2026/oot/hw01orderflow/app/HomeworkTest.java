package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.DeliveryTariff;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.SameDayDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.ConsoleNotifier;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

class HomeworkTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");
    private final InMemoryOrderRepository repository = new InMemoryOrderRepository();
    private final RecordingNotifier notifier = new RecordingNotifier();
    private final PlaceOrder placeOrder = new PlaceOrder(repository, notifier);

    @Test
    void countsBothExpressTariffsAndShowsTheirPromises() {
        SameDayDelivery sameDay = new SameDayDelivery();
        assertThat(sameDay.days()).isZero();
        assertThat(sameDay.cost(rubles(350))).isEqualTo(rubles(900));
        assertThat(sameDay.cost(rubles(20_000))).isEqualTo(rubles(900));

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try (PrintStream capture = new PrintStream(output, false, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            PlaceOrder console = new PlaceOrder(repository, new ConsoleNotifier());
            console.place(order(sameDay, 350));
            console.place(order(new ExpressDelivery(), 350));
            console.place(order(new CourierDelivery(), 350));
            console.place(order(new Pickup(), 350));
        } finally {
            System.setOut(original);
        }

        assertThat(output.toString(StandardCharsets.UTF_8).lines().toList()).containsExactly(
                "[EMAIL anna@example.ru] Анна, заказ ORD-1 принят. Сумма: 1250.00 руб. Экспресс-доставка: привезём сегодня.",
                "[EMAIL anna@example.ru] Анна, заказ ORD-2 принят. Сумма: 850.00 руб. Экспресс-доставка: привезём завтра.",
                "[EMAIL anna@example.ru] Анна, заказ ORD-3 принят. Сумма: 650.00 руб.",
                "[EMAIL anna@example.ru] Анна, заказ ORD-4 принят. Сумма: 350.00 руб.");
        assertThat(new TextSalesReport(repository).render()).contains("Заказов: 4, экспресс: 2");
    }

    @Test
    void rendersExpectedHtmlOnEveryCall() {
        placeOrder.place(order(new ExpressDelivery(), 64990)).pay();
        placeOrder.place(order(new CourierDelivery(), 350));
        Order shipped = placeOrder.place(order(new Pickup(), 700));
        shipped.pay();
        shipped.ship();
        HtmlSalesReport report = new HtmlSalesReport(repository);
        String expected = """
                <table>
                <tr><th>id</th><th>status</th><th>total</th></tr>
                <tr><td>ORD-1</td><td>PAID</td><td>65490.00 руб.</td></tr>
                <tr><td>ORD-2</td><td>NEW</td><td>650.00 руб.</td></tr>
                <tr><td>ORD-3</td><td>SHIPPED</td><td>700.00 руб.</td></tr>
                <tr><td colspan="2">Заказов: 3, экспресс: 1, крупнейший: ORD-1</td><td>66190.00 руб.</td></tr>
                </table>
                """;

        assertThat(report.render()).isEqualTo(expected);
        assertThat(report.render()).isEqualTo(expected);
    }

    @Test
    void rendersEmptyHtmlAndEscapesOrderId() {
        HtmlSalesReport report = new HtmlSalesReport(repository);
        assertThat(report.render()).isEqualTo("""
                <table>
                <tr><th>id</th><th>status</th><th>total</th></tr>
                <tr><td colspan="2">Заказов: 0, экспресс: 0, крупнейший: —</td><td>0.00 руб.</td></tr>
                </table>
                """);

        repository.save(order(new Pickup(), 350).build(new OrderId("<1&2>")));
        assertThat(report.render()).contains("<td>&lt;1&amp;2&gt;</td>", "крупнейший: &lt;1&amp;2&gt;</td>");
    }

    @Test
    void resumesOrderInItsPreviousStatus() {
        Order order = placeOrder.place(order(new Pickup(), 350));
        assertThatThrownBy(order::resume).isInstanceOf(IllegalStateException.class);
        assertThat(order.status()).isEqualTo(OrderStatus.NEW);

        order.hold();
        assertThat(order.status()).isEqualTo(OrderStatus.ON_HOLD);
        assertThatThrownBy(order::hold).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(order::pay).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(order::ship).isInstanceOf(IllegalStateException.class);
        assertThat(order.status()).isEqualTo(OrderStatus.ON_HOLD);
        order.resume();
        assertThat(order.status()).isEqualTo(OrderStatus.NEW);

        order.pay();
        order.hold();
        order.resume();
        assertThat(order.status()).isEqualTo(OrderStatus.PAID);
        order.ship();
        assertThatThrownBy(order::hold).isInstanceOf(IllegalStateException.class);
        assertThat(order.status()).isEqualTo(OrderStatus.SHIPPED);
    }

    @Test
    void keepsHeldOrderPaymentForRevenueAndRefund() {
        Order paid = placeOrder.place(order(new SameDayDelivery(), 350));
        paid.pay();
        paid.hold();
        Order unpaid = placeOrder.place(order(new ExpressDelivery(), 350));
        unpaid.hold();
        String report = new HtmlSalesReport(repository).render();
        assertThat(report).contains(
                "<td>ORD-1</td><td>ON_HOLD</td><td>1250.00 руб.</td>",
                "<td>ORD-2</td><td>ON_HOLD</td><td>850.00 руб.</td>",
                "Заказов: 2, экспресс: 2, крупнейший: ORD-1</td><td>1250.00 руб.</td>");

        CancelOrder cancelOrder = new CancelOrder(repository, notifier);
        cancelOrder.cancel(paid.id());
        cancelOrder.cancel(unpaid.id());
        assertThat(notifier.events).endsWith(
                "cancelled ORD-1 refund 1250.00 руб.", "cancelled ORD-2 refund 0.00 руб.");
        assertThat(paid.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(unpaid.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThatThrownBy(paid::resume).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(unpaid::hold).isInstanceOf(IllegalStateException.class);
    }

    private Order.Builder order(DeliveryTariff tariff, long price) {
        return Order.builder().customer(anna).item("Кружка", 1, rubles(price)).delivery(tariff);
    }
}
