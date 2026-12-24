package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.csu.iit.master2026.oot.hw02orderflow.app.*;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.*;

import java.time.Clock;

/**
 * Сборка приложения контейнером Spring.
 * Один бин Clock — его и подменяют тесты через @Primary.
 */
@Configuration
public class OrderFlowConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public OrderRepository orders() {
        return new InMemoryOrderRepository();
    }

    @Bean
    public Notifier notifier(Clock clock) {
        return new ThrottlingNotifier(
                new ConsoleNotifier(),
                clock,
                100);
    }

    @Bean
    public PlaceOrder placeOrder(OrderRepository orders, Notifier notifier, Clock clock) {
        return new PlaceOrder(orders, notifier, clock);
    }

    @Bean
    public PayOrder payOrder(OrderRepository orders, OrderEvents events) {
        return new PayOrder(orders, events);
    }

    @Bean
    public OrderEvents orderEvents(org.springframework.context.ApplicationEventPublisher publisher) {
        return new SpringOrderEvents(publisher);
    }

    @Bean
    public OrderPaidSubscriber orderPaidSubscriber(Notifier notifier) {
        return new OrderPaidSubscriber(notifier);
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

    @Bean
    public Accounting accounting(Clock clock) {
        return new Accounting(clock);
    }

    @Bean
    public OrderCancelledSubscriber orderCancelledSubscriber(Notifier notifier) {
        return new OrderCancelledSubscriber(notifier);
    }
}