package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CancelOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CompositeNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CsvSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PayOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PlaceOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.SalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.app.ShipOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.TextSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.ConsoleNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.RefundNotifier;

import java.time.Clock;

@Configuration
public class OrderFlowConfig {

    @Bean
    public OrderRepository orderRepository() {
        return new InMemoryOrderRepository();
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
    public PlaceOrder placeOrder(OrderRepository orderRepository, Notifier notifier, Clock clock) {
        return new PlaceOrder(orderRepository, notifier, clock);
    }

    @Bean
    public PayOrder payOrder(OrderRepository orderRepository, Notifier notifier) {
        return new PayOrder(orderRepository, notifier);
    }

    @Bean
    public ShipOrder shipOrder(OrderRepository orderRepository, Notifier notifier) {
        return new ShipOrder(orderRepository, notifier);
    }

    @Bean
    public CancelOrder cancelOrder(OrderRepository orderRepository, Notifier notifier) {
        return new CancelOrder(orderRepository, notifier);
    }

    @Bean
    public SalesReport textSalesReport(OrderRepository orderRepository) {
        return new TextSalesReport(orderRepository);
    }

    @Bean
    public SalesReport csvSalesReport(OrderRepository orderRepository) {
        return new CsvSalesReport(orderRepository);
    }
}
