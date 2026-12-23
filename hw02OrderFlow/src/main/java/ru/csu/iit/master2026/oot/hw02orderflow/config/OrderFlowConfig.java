package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.SpringOrderEvents;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.PaymentListener;
import org.springframework.context.annotation.Configuration;
import ru.csu.iit.master2026.oot.hw02orderflow.app.*;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.ConsoleNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.RefundNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.MessageTemplates;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.RuTemplates;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;

import java.time.Clock;
import java.util.List;
import java.util.Set;

@Configuration
public class OrderFlowConfig {

    @Bean
    public OrderRepository orders() {
        return new InMemoryOrderRepository();
    }

    @Bean
    public MessageTemplates templates() {
        return new RuTemplates();
    }

    @Bean
    public Notifier notifier(MessageTemplates templates) {
        return new CompositeNotifier(new RefundNotifier(), new ConsoleNotifier(templates));
    }

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public PlaceOrder placeOrder(OrderRepository orders, Notifier notifier, Clock clock) {
        return new PlaceOrder(orders, notifier, List.of(
                new PromoValidCheck(clock),
                new TrustedCustomerCheck(Set.of()),
                new MaxTotalCheck(Money.rubles(1_000_000))));
    }

    @Bean
    public OrderEvents orderEvents(ApplicationEventPublisher publisher) {
        return new SpringOrderEvents(publisher);
    }

    @Bean
    public PaymentListener paymentListener(Notifier notifier) {
        return new PaymentListener(notifier);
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
}
