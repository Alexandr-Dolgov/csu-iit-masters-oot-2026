package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.csu.iit.master2026.oot.hw02orderflow.app.*;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.*;
import java.time.ZoneId;

import java.time.Clock;

@Configuration
public class OrderFlowConfig {

    @Bean
    public OrderRepository orders() {
        return new InMemoryOrderRepository();
    }

    @Bean
    public QuietHoursNotifier notifier(Clock clock) {
        return new QuietHoursNotifier(new ConsoleNotifier(), clock);
    }

    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("Asia/Yekaterinburg"));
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
    public OrderEvents orderEvents(
            ApplicationEventPublisher publisher) {
        return new SpringOrderEvents(publisher);
    }

    @Bean
    public PaidOrderListener paidOrderListener(Notifier notifier) {
        return new PaidOrderListener(notifier);
    }

    @Bean
    public Accounting accounting(Clock clock) {
        return new Accounting(clock);
    }

    @Bean
    public CancelledOrderListener cancelledOrderListener(Notifier notifier) {
        return new CancelledOrderListener(notifier);
    }
}