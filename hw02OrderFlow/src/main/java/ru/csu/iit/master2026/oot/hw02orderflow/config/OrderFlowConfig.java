package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CachingOrderHistory;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CancelOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CsvSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderEvents;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PayOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PlaceOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.ShipOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.TextSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.Accounting;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.ConsoleNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.OrderCancelledNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.OrderPaidNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.SpringOrderEvents;

import java.time.Clock;
import java.time.Duration;

/**
 * Сборка приложения: контейнер создаёт бины и передаёт зависимости параметрами {@code @Bean}-методов.
 * Сценарии и {@code domain} о Spring не знают.
 */
@Configuration
public class OrderFlowConfig {

    @Bean
    public OrderRepository orders() {
        return new InMemoryOrderRepository();
    }

    @Bean
    public Notifier notifier() {
        return new ConsoleNotifier();
    }

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public CachingOrderHistory orderHistory(OrderRepository orders, Clock clock) {
        return new CachingOrderHistory(orders, clock, Duration.ofMinutes(1));
    }

    @Bean
    public PlaceOrder placeOrder(OrderRepository orders, Notifier notifier, Clock clock) {
        return new PlaceOrder(orders, notifier, clock);
    }

    @Bean
    public OrderEvents orderEvents(ApplicationEventPublisher publisher) {
        return new SpringOrderEvents(publisher);
    }

    @Bean
    public OrderPaidNotifier orderPaidNotifier(Notifier notifier) {
        return new OrderPaidNotifier(notifier);
    }

    @Bean
    public PayOrder payOrder(OrderRepository orders, OrderEvents events) {
        return new PayOrder(orders, events);
    }

    @Bean
    public ShipOrder shipOrder(OrderRepository orders, Notifier notifier) {
        return new ShipOrder(orders, notifier);
    }

    @Bean
    public OrderCancelledNotifier orderCancelledNotifier(Notifier notifier) {
        return new OrderCancelledNotifier(notifier);
    }

    @Bean
    public Accounting accounting(Clock clock) {
        return new Accounting(clock);
    }

    @Bean
    public CancelOrder cancelOrder(OrderRepository orders, OrderEvents events) {
        return new CancelOrder(orders, events);
    }

    @Bean
    public TextSalesReport textSalesReport(CachingOrderHistory orders) {
        return new TextSalesReport(orders);
    }

    @Bean
    public CsvSalesReport csvSalesReport(CachingOrderHistory orders) {
        return new CsvSalesReport(orders);
    }
}
