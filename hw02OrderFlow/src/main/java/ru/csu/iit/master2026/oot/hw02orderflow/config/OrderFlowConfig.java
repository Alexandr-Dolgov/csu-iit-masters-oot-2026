package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.csu.iit.master2026.oot.hw02orderflow.app.*;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.*;

import java.time.Clock;

@Configuration
public class OrderFlowConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public OrderRepository orderRepository() {
        return new InMemoryOrderRepository();
    }

    @Bean
    public Notifier notifier(Clock clock) {
        Notifier base = new CompositeNotifier(new RefundNotifier(), new ConsoleNotifier());
        return new QuietHoursNotifier(base, clock);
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
    public ShipOrder shipOrder(OrderRepository orders, OrderEvents events) {
        return new ShipOrder(orders, events);
    }

    @Bean
    public CancelOrder cancelOrder(OrderRepository orders, Notifier notifier) {
        return new CancelOrder(orders, notifier);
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
    public OrderEvents orderEvents(org.springframework.context.ApplicationEventPublisher publisher) {
        return new SpringOrderEvents(publisher);
    }

    @Bean
    public OrderPaidListener orderPaidListener(Notifier notifier) {
        return new OrderPaidListener(notifier);
    }

    @Bean
    public LoyaltyPoints loyaltyPoints(Clock clock) {
        return new LoyaltyPoints(clock);
    }
}