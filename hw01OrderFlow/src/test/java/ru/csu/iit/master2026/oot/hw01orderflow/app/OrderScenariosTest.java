package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderItem;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.SameDayDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.ConsoleNotifier;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

class OrderScenariosTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");
    private final List<OrderItem> laptop = List.of(new OrderItem("Ноутбук", 1, rubles(64990)));

    private final InMemoryOrderRepository repository = new InMemoryOrderRepository();
    private final RecordingNotifier notifier = new RecordingNotifier();
    private final PlaceOrder placeOrder = new PlaceOrder(repository, notifier);
    private final PayOrder payOrder = new PayOrder(repository, notifier);
    private final CancelOrder cancelOrder = new CancelOrder(repository, notifier);

    @Test
    void заказ_сохранён_и_клиент_уведомлён() {
        Order order = placeOrder.place(
                Order.builder().customer(anna).items(laptop).delivery(new ExpressDelivery()));

        assertThat(repository.find(order.id())).contains(order);
        assertThat(notifier.events).containsExactly("placed ORD-1");
    }

    @Test
    void оплата_не_по_чеку_отклоняется() {
        Order order = placeOrder.place(
                Order.builder().customer(anna).items(laptop).delivery(new CourierDelivery()));

        assertThatThrownBy(() -> payOrder.pay(order.id(), rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(order.status()).isEqualTo(OrderStatus.NEW);
    }

    @Test
    void отмена_оплаченного_возвращает_деньги() {
        Order order = placeOrder.place(
                Order.builder().customer(anna).items(laptop).delivery(new CourierDelivery()));
        payOrder.pay(order.id(), rubles(64990));

        cancelOrder.cancel(order.id());

        assertThat(notifier.events).containsExactly(
                "placed ORD-1", "paid ORD-1", "cancelled ORD-1 refund 64990.00 руб.");
    }

    @Test
    void уведомления_экспресс_доставки_содержат_срок() {
        var output = new ByteArrayOutputStream();
        var original = System.out;

        try {
            System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));

            var consolePlaceOrder = new PlaceOrder(repository, new ConsoleNotifier());

            consolePlaceOrder.place(Order.builder()
                    .customer(anna)
                    .items(laptop)
                    .delivery(new ExpressDelivery()));

            consolePlaceOrder.place(Order.builder()
                    .customer(anna)
                    .items(laptop)
                    .delivery(new SameDayDelivery()));
        } finally {
            System.setOut(original);
        }

        assertThat(output.toString(StandardCharsets.UTF_8))
                .contains("Экспресс-доставка: привезём завтра.")
                .contains("Экспресс-доставка: привезём сегодня.");
    }

    @Test
    void обычная_доставка_не_содержит_обещания_срока() {
        var output = new ByteArrayOutputStream();
        var original = System.out;

        try {
            System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));

            var consolePlaceOrder = new PlaceOrder(repository, new ConsoleNotifier());

            consolePlaceOrder.place(Order.builder()
                    .customer(anna)
                    .items(laptop)
                    .delivery(new CourierDelivery()));

            consolePlaceOrder.place(Order.builder()
                    .customer(anna)
                    .items(laptop)
                    .delivery(new Pickup()));
        } finally {
            System.setOut(original);
        }

        assertThat(output.toString(StandardCharsets.UTF_8))
                .contains("ORD-1", "ORD-2")
                .doesNotContain("Экспресс-доставка");
    }

    @Test
    void отмена_заказа_на_сборке_возвращает_95_процентов() {
        Order order = placeOrder.place(
                Order.builder().customer(anna)
                        .items(laptop)
                        .delivery(new CourierDelivery()));

        payOrder.pay(order.id(), rubles(64990));
        order.assemble();

        cancelOrder.cancel(order.id());

        assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(notifier.events).containsExactly(
                "placed ORD-1",
                "paid ORD-1",
                "cancelled ORD-1 refund 61740.50 руб.");
    }

    @Test
    void отмена_неоплаченного_заказа_без_возврата() {
        Order order = placeOrder.place(
                Order.builder().customer(anna)
                        .items(laptop)
                        .delivery(new CourierDelivery()));

        cancelOrder.cancel(order.id());

        assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.refund()).isEqualTo(rubles(0));
    }

    @Test
    void заказ_на_сборке_нельзя_оплатить_повторно() {
        Order order = placeOrder.place(
                Order.builder().customer(anna)
                        .items(laptop)
                        .delivery(new CourierDelivery()));

        payOrder.pay(order.id(), rubles(64990));
        order.assemble();

        assertThatThrownBy(order::pay)
                .isInstanceOf(IllegalStateException.class);

        assertThat(order.status()).isEqualTo(OrderStatus.ASSEMBLING);
    }
}
