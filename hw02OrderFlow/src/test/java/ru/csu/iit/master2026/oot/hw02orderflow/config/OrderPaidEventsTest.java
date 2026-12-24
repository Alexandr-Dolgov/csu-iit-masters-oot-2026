package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderPaid;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PayOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PlaceOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class OrderPaidEventsTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    @Test
    void оплата_печатает_прежнюю_строку() {
        String out = capture(() -> {
            try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class)) {
                placeAndPay(context.getBean(PlaceOrder.class), context.getBean(PayOrder.class));
            }
        });

        assertThat(out).contains("[EMAIL anna@example.ru] Заказ ORD-1 оплачен");
    }

    @Test
    void новый_подписчик_подключается_без_правки_конфигурации() {
        try (var context = new AnnotationConfigApplicationContext(
                OrderFlowConfig.class, ExtraPaidListenerConfig.class)) {
            Order order = placeAndPay(context.getBean(PlaceOrder.class), context.getBean(PayOrder.class));

            assertThat(context.getBean(ExtraPaidListener.class).paid).containsExactly(order);
        }
    }

    private Order placeAndPay(PlaceOrder placeOrder, PayOrder payOrder) {
        Order order = placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new CourierDelivery()));
        payOrder.pay(order.id(), order.total());
        return order;
    }

    @Configuration
    static class ExtraPaidListenerConfig {

        @Bean
        ExtraPaidListener extraPaidListener() {
            return new ExtraPaidListener();
        }
    }

    static final class ExtraPaidListener {

        final List<Order> paid = new ArrayList<>();

        @EventListener
        void on(OrderPaid event) {
            paid.add(event.order());
        }
    }

    private static String capture(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try {
            action.run();
        } finally {
            System.setOut(original);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }
}
