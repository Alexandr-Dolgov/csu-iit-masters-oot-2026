package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.csu.iit.master2026.oot.hw02orderflow.app.*;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.*;

import java.time.Clock;
import java.util.List;
import java.util.Set;

@Configuration
public class OrderFlowConfig {

    @Bean
    public OrderRepository orderRepository() {
        return new InMemoryOrderRepository();
    }

    @Bean
    public Notifier notifier(Clock clock) {
        var client = new ConsoleNotifier(List.of(
                new SmsForCustomers(Set.of()),
                new SmsForLargeOrders(Money.rubles(10_000)),
                new EmailRule()
        ));

        return new CompositeNotifier(
                new RefundNotifier(),
                new ThrottlingNotifier(client, clock, 4)
        );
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
    public TextSalesReport textSalesReport(OrderHistory orders) {
        return new TextSalesReport(orders);
    }

    @Bean
    public CsvSalesReport csvSalesReport(OrderHistory orders) {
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