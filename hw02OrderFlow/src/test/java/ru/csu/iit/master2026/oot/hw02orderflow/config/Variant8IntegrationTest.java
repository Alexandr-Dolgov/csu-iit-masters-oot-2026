package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import ru.csu.iit.master2026.oot.hw02orderflow.app.AuditingOrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CsvSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderHistory;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PayOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PlaceOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.ShipOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.TextSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryAuditLog;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.LoyaltyPoints;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class Variant8IntegrationTest {

    @Configuration
    static class TestConfig {
        @Bean
        @Primary
        Clock fixedClock() {
            return spy(Clock.fixed(Instant.parse("2026-12-10T10:00:00+05:00"),
                    ZoneId.of("Asia/Yekaterinburg")));
        }

        @Bean
        @Primary
        Notifier testNotifier() {
            return mock(Notifier.class);
        }
    }

    private final AnnotationConfigApplicationContext context =
            new AnnotationConfigApplicationContext(OrderFlowConfig.class, TestConfig.class);
    private final InMemoryAuditLog log = context.getBean(InMemoryAuditLog.class);
    private final LoyaltyPoints points = context.getBean(LoyaltyPoints.class);
    private final Notifier notifier = context.getBean(Notifier.class);
    private final ShipOrder shipping = context.getBean(ShipOrder.class);
    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    @AfterEach
    void closeContext() {
        context.close();
    }

    @Test
    void сценарии_и_оба_отчёта_используют_один_прокси_с_журналом() {
        OrderRepository orders = context.getBean(OrderRepository.class);
        assertThat(orders).isInstanceOf(AuditingOrderRepository.class);
        assertThat(context.getBean(OrderHistory.class)).isSameAs(orders);

        Order order = place();
        pay(order);
        shipping.ship(order.id());
        context.getBean(TextSalesReport.class).render();
        context.getBean(CsvSalesReport.class).render();

        assertThat(log.entries()).containsExactly(
                "2026-12-10 10:00:00 nextId ORD-1",
                "2026-12-10 10:00:00 save ORD-1 NEW",
                "2026-12-10 10:00:00 find ORD-1 found",
                "2026-12-10 10:00:00 save ORD-1 PAID",
                "2026-12-10 10:00:00 find ORD-1 found",
                "2026-12-10 10:00:00 save ORD-1 SHIPPED",
                "2026-12-10 10:00:00 findAll 1",
                "2026-12-10 10:00:00 findAll 1");
    }

    @Test
    void только_отправка_начисляет_баллы_и_уведомляет_о_доставке() {
        Order order = place();
        pay(order);
        assertThat(points.balance(anna.id())).isEqualTo(Money.ZERO);
        verify(notifier, never()).orderShipped(order);

        shipping.ship(order.id());

        verify(notifier).orderShipped(order);
        assertThat(points.balance(anna.id())).isEqualTo(new Money(65_490));
    }

    @Test
    void повторная_отправка_не_дублирует_уведомление_и_баллы() {
        Order order = place();
        pay(order);
        shipping.ship(order.id());

        assertThatThrownBy(() -> shipping.ship(order.id())).isInstanceOf(IllegalStateException.class);

        verify(notifier).orderShipped(order);
        assertThat(points.balance(anna.id())).isEqualTo(new Money(65_490));
    }

    @Test
    void аудит_и_срок_баллов_определяются_по_дате_отправки() {
        Order order = place();
        pay(order);
        Clock clock = context.getBean(Clock.class);
        doReturn(Instant.parse("2026-12-11T10:00:00+05:00")).when(clock).instant();
        shipping.ship(order.id());
        assertThat(log.entries()).endsWith("2026-12-11 10:00:00 save ORD-1 SHIPPED");

        doReturn(Instant.parse("2027-12-10T23:59:59+05:00")).when(clock).instant();
        assertThat(points.balance(anna.id())).isEqualTo(new Money(65_490));
        doReturn(Instant.parse("2027-12-11T00:00:00+05:00")).when(clock).instant();
        assertThat(points.balance(anna.id())).isEqualTo(Money.ZERO);
    }

    private Order place() {
        return context.getBean(PlaceOrder.class).place(Order.builder()
                .customer(anna).item("Ноутбук", 1, rubles(64990)).delivery(new ExpressDelivery()));
    }

    private void pay(Order order) {
        context.getBean(PayOrder.class).pay(order.id(), order.total());
    }
}
