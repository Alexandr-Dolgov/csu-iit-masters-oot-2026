package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CancelOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CompositeNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CsvSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderEvents;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderHistory;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PayOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PlaceOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.ShipOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.TextSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.ConsoleNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.LoyaltyPoints;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.MessageTemplates;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.OrderPaidNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.OrderShippedNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.RefundNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.RuTemplates;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.SpringOrderEvents;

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
    public MessageTemplates messageTemplates() {
        return new RuTemplates();
    }

    @Bean
    public Notifier notifier(MessageTemplates templates) {
        return new CompositeNotifier(new RefundNotifier(), new ConsoleNotifier(templates));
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
    public OrderShippedNotifier orderShippedNotifier(Notifier notifier) {
        return new OrderShippedNotifier(notifier);
    }

    @Bean
    public LoyaltyPoints loyaltyPoints(Clock clock) {
        return new LoyaltyPoints(clock);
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
    public TextSalesReport textSalesReport(OrderHistory history) {
        return new TextSalesReport(history);
    }

    @Bean
    public CsvSalesReport csvSalesReport(OrderHistory history) {
        return new CsvSalesReport(history);
    }
}
