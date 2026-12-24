package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CancelOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderCancelled;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderEvent;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderEvents;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class AccountingTest {

    private static final Clock DEC_10 = Clock.fixed(
            Instant.parse("2026-12-10T10:00:00+05:00"), ZoneId.of("Asia/Yekaterinburg"));

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    private Order sampleOrder(boolean paid) {
        Order order = Order.builder()
                .customer(anna)
                .item("Чайник", 1, rubles(2490))
                .item("Кружка", 2, rubles(350))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));
        if (paid) {
            order.pay();
        }
        return order;
    }

    private static List<String> captureLines(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try {
            action.run();
        } finally {
            System.setOut(original);
        }
        String text = buffer.toString(StandardCharsets.UTF_8).strip();
        return text.isEmpty() ? List.of() : text.lines().toList();
    }

    @Configuration
    static class ReversedOrderConfig {
        @Bean
        OrderRepository orderRepository() {
            return new InMemoryOrderRepository();
        }

        @Bean
        OrderEvents orderEvents(ApplicationEventPublisher publisher) {
            return new SpringOrderEvents(publisher);
        }

        @Bean
        Notifier notifier() {
            return new ConsoleNotifier();
        }

        // Специально объявляем подписчика уведомлений РАНЬШЕ бухгалтерии:
        // порядок вывода всё равно должен быть: сначала «Возврат ...», потом «отменён».
        @Bean
        OrderCancelledNotificationListener orderCancelledNotificationListener(Notifier notifier) {
            return new OrderCancelledNotificationListener(notifier);
        }

        @Bean
        Accounting accounting() {
            return new Accounting(DEC_10);
        }

        @Bean
        CancelOrder cancelOrder(OrderRepository orders, OrderEvents events) {
            return new CancelOrder(orders, events);
        }
    }

    @Test
    void при_ненулевом_возврате_бухгалтерия_печатает_строку_с_датой() {
        Accounting accounting = new Accounting(DEC_10);
        Order order = sampleOrder(true);

        List<String> lines = captureLines(() ->
                accounting.onOrderCancelled(new OrderCancelled(order, rubles(3490))));

        assertThat(lines).containsExactly("Возврат 3490.00 руб. по заказу ORD-1, 10.12.2026");
    }

    @Test
    void при_нулевом_возврате_бухгалтерия_молчит() {
        Accounting accounting = new Accounting(DEC_10);
        Order order = sampleOrder(false);

        List<String> lines = captureLines(() ->
                accounting.onOrderCancelled(new OrderCancelled(order, Money.ZERO)));

        assertThat(lines).isEmpty();
    }

    @Test
    void CancelOrder_публикует_OrderCancelled_без_контейнера() {
        OrderRepository orders = new InMemoryOrderRepository();
        Order order = sampleOrder(true);
        orders.save(order);
        List<OrderEvent> published = new ArrayList<>();
        CancelOrder cancelOrder = new CancelOrder(orders, published::add);

        cancelOrder.cancel(order.id());

        assertThat(published).containsExactly(new OrderCancelled(order, rubles(3490)));
    }

    @Test
    void порядок_строк_не_зависит_от_порядка_бинов_в_конфигурации() {
        try (var context = new AnnotationConfigApplicationContext(ReversedOrderConfig.class)) {
            OrderRepository orders = context.getBean(OrderRepository.class);
            CancelOrder cancelOrder = context.getBean(CancelOrder.class);
            Order order = sampleOrder(true);
            orders.save(order);

            List<String> lines = captureLines(() -> cancelOrder.cancel(order.id()));

            assertThat(lines).containsExactly(
                    "Возврат 3490.00 руб. по заказу ORD-1, 10.12.2026",
                    "[EMAIL anna@example.ru] Заказ ORD-1 отменён"
            );
        }
    }
}
