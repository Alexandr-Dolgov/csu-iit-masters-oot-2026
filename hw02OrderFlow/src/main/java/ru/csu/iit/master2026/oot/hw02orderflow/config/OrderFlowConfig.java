package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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
import ru.csu.iit.master2026.oot.hw02orderflow.infra.CustomerNotifications;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.RefundNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.SpringOrderEvents;

import java.time.Clock;

/**
 * Сборка приложения. Единственное место, где названы конкретные хранилище, уведомления и часы.
 * Каждый бин один на контекст, поэтому все сценарии и отчёты работают с одним хранилищем.
 */
@Configuration
public class OrderFlowConfig {

    @Bean
    public OrderRepository orderRepository() {
        return new InMemoryOrderRepository();
    }

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    /** Возвраты — бухгалтерии, остальное — клиенту. Для сценариев это один нотификатор. */
    @Bean
    public Notifier notifier() {
        return new CompositeNotifier(new RefundNotifier(), new ConsoleNotifier());
    }

    /** Издатель — сам контекст. Новый подписчик — новый бин с @EventListener, здесь ничего не меняется. */
    @Bean
    public OrderEvents orderEvents(ApplicationEventPublisher publisher) {
        return new SpringOrderEvents(publisher);
    }

    @Bean
    public CustomerNotifications customerNotifications(Notifier notifier) {
        return new CustomerNotifications(notifier);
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
    public TextSalesReport textSalesReport(OrderRepository orders) {
        return new TextSalesReport(orders);
    }

    @Bean
    public CsvSalesReport csvSalesReport(OrderRepository orders) {
        return new CsvSalesReport(orders);
    }
}
