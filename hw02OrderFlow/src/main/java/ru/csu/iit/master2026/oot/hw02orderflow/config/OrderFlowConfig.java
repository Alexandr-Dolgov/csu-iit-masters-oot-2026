package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.csu.iit.master2026.oot.hw02orderflow.app.*;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.*;

import java.time.Clock;
import java.util.Set;
import java.util.List;

@Configuration
public class OrderFlowConfig {

    // хранилище заказов
    @Bean
    public OrderRepository orderRepository() {
        return new InMemoryOrderRepository();
    }

    // нотификатор
    //@Bean
    //public Notifier notifier() {
        //return new CompositeNotifier(new RefundNotifier(), new ConsoleNotifier());
    //}

    @Bean
    public Notifier notifier() {
        Notifier base = new CompositeNotifier(
                new RefundNotifier(),
                new ConsoleNotifier(List.of(
                        new SmsForCustomers(Set.of(
                                new CustomerId("c-2"))),
                        new SmsForLargeOrders(Money.rubles(10_000)),
                        new EmailRule())));

        return new QuietHoursNotifier(base, clock());
    }

    @Bean
    public OrderEvents orderEvents(org.springframework.context.ApplicationEventPublisher publisher) {
        return new SpringOrderEvents(publisher);
    }

    @Bean
    public OrderPaidNotificationListener orderPaidNotificationListener(Notifier notifier) {
        return new OrderPaidNotificationListener(notifier);
    }

    // часы
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    // сценарии закзов
    @Bean
    public PlaceOrder placeOrder(OrderRepository orders, Notifier notifier, Clock clock) {
        return new PlaceOrder(orders, notifier, clock);
    }

    //@Bean
    //public PayOrder payOrder(OrderRepository orders, Notifier notifier) {
        //return new PayOrder(orders, notifier);
    //}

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

    // сценарии
    @Bean
    public TextSalesReport textSalesReport(OrderHistory history) {
        return new TextSalesReport(history);
    }

    @Bean
    public CsvSalesReport csvSalesReport(OrderHistory history) {
        return new CsvSalesReport(history);
    }
}
