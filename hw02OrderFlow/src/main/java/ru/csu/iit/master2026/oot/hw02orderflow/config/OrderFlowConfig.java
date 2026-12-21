package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import ru.csu.iit.master2026.oot.hw02orderflow.app.*;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.*;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Clock;

@Configuration
public class OrderFlowConfig {

    @Bean
    public OrderRepository orderRepository() {
        return new InMemoryOrderRepository();
    }

    @Bean
    public Notifier notifier() {
        return new CompositeNotifier(
                new RefundNotifier(),
                new ConsoleNotifier()
        );
    }

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public PlaceOrder placeOrder(
            OrderRepository orders,
            Notifier notifier,
            Clock clock
    ) {
        return new PlaceOrder(orders, notifier, clock);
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
    public OrderEvents orderEvents(ApplicationEventPublisher publisher) {
        return new SpringOrderEvents(publisher);
    }

    @Bean
    public OrderPaidListener orderPaidListener(Notifier notifier) {
        return new OrderPaidListener(notifier);
    }
}
