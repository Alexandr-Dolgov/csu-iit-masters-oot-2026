package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import ru.csu.iit.master2026.oot.hw02orderflow.app.*;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.ConsoleNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.OrderPaidListener;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.RefundNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.SpringOrderEvents;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Set;

@Configuration
public class OrderFlowConfig {

    @Bean
    public OrderRepository orders() {
        return new InMemoryOrderRepository();
    }

    @Bean
    @Primary
    public CachingOrderHistory orderHistory(OrderRepository orders, Clock clock) {
        return new CachingOrderHistory(orders, clock, Duration.ofMinutes(1));
    }

    @Bean
    public Notifier notifier() {
        return new CompositeNotifier(new RefundNotifier(), new ConsoleNotifier());
    }

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public PlaceOrder placeOrder(OrderRepository orders, Notifier notifier, Clock clock) {
        List<OrderCheck> checks = List.of(
                new PromoValidCheck(clock),
                new TrustedCustomerCheck(Set.of()),
                new MaxTotalCheck(Money.rubles(1_000_000)));
        return new PlaceOrder(orders, notifier, checks);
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
}
