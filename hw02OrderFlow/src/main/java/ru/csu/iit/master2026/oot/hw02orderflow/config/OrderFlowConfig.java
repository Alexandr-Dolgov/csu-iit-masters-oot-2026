package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.csu.iit.master2026.oot.hw02orderflow.app.*;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.Accounting;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.ConsoleNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryAuditLog;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.OrderCancelledListener;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.OrderPaidListener;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.SpringOrderEvents;

import java.time.Clock;

@Configuration
public class OrderFlowConfig {

    @Bean
    public AuditLog auditLog() {
        return new InMemoryAuditLog();
    }

    @Bean
    public OrderRepository orders(Clock clock, AuditLog auditLog) {
        return new AuditingOrderRepository(new InMemoryOrderRepository(), clock, auditLog);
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
    public PlaceOrder placeOrder(OrderRepository orders, Notifier notifier, Clock clock) {
        return new PlaceOrder(orders, notifier, clock);
    }

    @Bean
    public OrderEvents orderEvents(ApplicationEventPublisher publisher) {
        return new SpringOrderEvents(publisher);
    }

    @Bean
    public OrderPaidListener orderPaidListener(Notifier notifier) {
        return new OrderPaidListener(notifier);
    }

    @Bean
    public Accounting accounting(Clock clock) {
        return new Accounting(clock);
    }

    @Bean
    public OrderCancelledListener orderCancelledListener(Notifier notifier) {
        return new OrderCancelledListener(notifier);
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
    public CancelOrder cancelOrder(OrderRepository orders, OrderEvents events) {
        return new CancelOrder(orders, events);
    }

    @Bean
    public TextSalesReport textSalesReport(OrderRepository orders) {
        return new TextSalesReport(orders);
    }

    @Bean
    public CsvSalesReport csvSalesReport(OrderRepository orders) {
        return new CsvSalesReport(orders);
    }
}
