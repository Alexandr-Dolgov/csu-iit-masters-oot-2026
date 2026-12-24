
package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import ru.csu.iit.master2026.oot.hw02orderflow.app.*;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.*;

import java.time.Clock;

@Configuration
public class OrderFlowConfig {

    // Хранилище заказов
    @Bean
    public OrderRepository orderRepository() {
        return new InMemoryOrderRepository();
    }

    // Уведомления
    @Bean
    public Notifier notifier() {
        Notifier base = new CompositeNotifier(
                new RefundNotifier(),
                new ConsoleNotifier()
        );

        return new QuietHoursNotifier(base, clock());
    }

    // События Spring
    @Bean
    public OrderEvents orderEvents(ApplicationEventPublisher publisher) {
        return new SpringOrderEvents(publisher);
    }

    // Слушатель события оплаты
    @Bean
    public OrderPaidNotificationListener orderPaidNotificationListener(
            Notifier notifier) {
        return new OrderPaidNotificationListener(notifier);
    }

    // Часы
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    // Сценарии заказов
    @Bean
    public PlaceOrder placeOrder(
            OrderRepository orders,
            Notifier notifier,
            Clock clock) {
        return new PlaceOrder(orders, notifier, clock);
    }

    @Bean
    public PayOrder payOrder(
            OrderRepository orders,
            OrderEvents events) {
        return new PayOrder(orders, events);
    }

    @Bean
    public ShipOrder shipOrder(
            OrderRepository orders,
            Notifier notifier) {
        return new ShipOrder(orders, notifier);
    }

    @Bean
    public CancelOrder cancelOrder(
            OrderRepository orders,
            Notifier notifier) {
        return new CancelOrder(orders, notifier);
    }

    // Отчёты
    @Bean
    public TextSalesReport textSalesReport(OrderHistory history) {
        return new TextSalesReport(history);
    }

    @Bean
    public CsvSalesReport csvSalesReport(OrderHistory history) {
        return new CsvSalesReport(history);
    }
}
