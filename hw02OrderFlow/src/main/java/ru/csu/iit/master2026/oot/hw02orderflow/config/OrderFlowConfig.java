package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CancelOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CompositeNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CsvSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.app.FallbackNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderEvents;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PayOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PlaceOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.SalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.app.ShipOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.TextSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.ConsoleNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.OrderPaidNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.RefundNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.SpringOrderEvents;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.SmsNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;

import java.time.Clock;
import java.time.ZoneId;
import java.util.List;

@Configuration
public class OrderFlowConfig {

    @Bean
    public OrderRepository orderRepository() {
        return new InMemoryOrderRepository();
    }

    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("Asia/Yekaterinburg"));
    }

    @Bean
    public SmsGatewayClient smsGatewayClient() {
        return new SmsGatewayClient(0);
    }

    @Bean
    public SmsNotifier smsNotifier(SmsGatewayClient gateway) {
        return new SmsNotifier(gateway);
    }

    @Bean
    public ConsoleNotifier consoleNotifier() {
        return new ConsoleNotifier();
    }

    @Bean
    public FallbackNotifier fallbackNotifier(
            ConsoleNotifier consoleNotifier,
            SmsNotifier smsNotifier,
            Clock clock
    ) {
        return new FallbackNotifier(
                List.of(consoleNotifier, smsNotifier),
                clock
        );
    }

    @Bean
    public RefundNotifier refundNotifier() {
        return new RefundNotifier();
    }

    @Bean
    @Primary
    public Notifier notifier(
            RefundNotifier refundNotifier,
            FallbackNotifier fallbackNotifier
    ) {
        return new CompositeNotifier(refundNotifier, fallbackNotifier);
    }

    @Bean
    public PlaceOrder placeOrder(OrderRepository orderRepository, Notifier notifier, Clock clock) {
        return new PlaceOrder(orderRepository, notifier, clock);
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
    public PayOrder payOrder(OrderRepository orderRepository, OrderEvents orderEvents) {
        return new PayOrder(orderRepository, orderEvents);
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
