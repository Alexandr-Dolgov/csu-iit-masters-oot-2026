package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.csu.iit.master2026.oot.hw02orderflow.app.AuditLog;
import ru.csu.iit.master2026.oot.hw02orderflow.app.AuditingOrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CancelOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CompositeNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CsvSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderEvents;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PayOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PlaceOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.ShipOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.TextSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.ConsoleNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryAuditLog;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.OrderPaidNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.SpringOrderEvents;
import ru.csu.iit.master2026.oot.hw02orderflow.app.MaxTotalCheck;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderCheck;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PromoValidCheck;
import ru.csu.iit.master2026.oot.hw02orderflow.app.TrustedCustomerCheck;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;

import java.util.List;
import java.util.Set;

import java.time.Clock;

@Configuration
public class OrderFlowConfig {

    @Bean
    public AuditLog auditLog() {
        return new InMemoryAuditLog();
    }

    @Bean
    public OrderRepository orderRepository(AuditLog log, Clock clock) {
        return new AuditingOrderRepository(new InMemoryOrderRepository(), clock, log);
    }

    @Bean
    public Notifier notifier() {
        return new CompositeNotifier(new ConsoleNotifier());
    }

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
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
    public List<OrderCheck> orderChecks(Clock clock) {
        return List.of(
                new PromoValidCheck(clock),
                new TrustedCustomerCheck(Set.of()),
                new MaxTotalCheck(Money.rubles(1_000_000)));
    }

    @Bean
    public PlaceOrder placeOrder(OrderRepository orders, Notifier notifier, List<OrderCheck> checks) {
        return new PlaceOrder(orders, notifier, checks);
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