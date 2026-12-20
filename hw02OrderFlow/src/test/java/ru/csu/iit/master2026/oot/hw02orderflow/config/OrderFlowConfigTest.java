package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CancelOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CsvSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderHistory;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PayOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PlaceOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.ShipOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.TextSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Promo;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class OrderFlowConfigTest {

    private static final ZoneId CHELYABINSK = ZoneId.of("Asia/Yekaterinburg");
    private static final Clock DEC_31 = Clock.fixed(Instant.parse("2026-12-31T18:59:00Z"), CHELYABINSK);
    private static final Clock JAN_1 = Clock.fixed(Instant.parse("2026-12-31T19:00:00Z"), CHELYABINSK);

    @Test
    void все_девять_бинов_доступны_по_типу() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class)) {
            for (Class<?> type : List.of(OrderRepository.class, Notifier.class, Clock.class,
                    PlaceOrder.class, PayOrder.class, ShipOrder.class, CancelOrder.class,
                    TextSalesReport.class, CsvSalesReport.class)) {
                assertThat(context.getBeansOfType(type)).as(type.getSimpleName()).hasSize(1);
            }
            assertThat(context.getBean(OrderHistory.class)).isSameAs(context.getBean(OrderRepository.class));
        }
    }

    @Test
    void сценарии_работают_с_общим_хранилищем() {
        try (var context = contextWithClock(DEC_31)) {
            PlaceOrder place = context.getBean(PlaceOrder.class);
            Order first = place.place(draft());
            Order second = place.place(draft());

            context.getBean(PayOrder.class).pay(first.id(), first.total());
            context.getBean(ShipOrder.class).ship(first.id());
            context.getBean(CancelOrder.class).cancel(second.id());

            assertThat(context.getBean(OrderRepository.class).findAll())
                    .extracting(Order::status)
                    .containsExactlyInAnyOrder(OrderStatus.SHIPPED, OrderStatus.CANCELLED);
        }
    }

    @Test
    void оба_отчёта_видят_оплаченный_заказ() {
        try (var context = contextWithClock(DEC_31)) {
            Order order = context.getBean(PlaceOrder.class).place(draft());
            context.getBean(PayOrder.class).pay(order.id(), order.total());

            assertThat(context.getBean(TextSalesReport.class).render())
                    .contains(order.id() + "  PAID", "350.00 руб.");
            assertThat(context.getBean(CsvSalesReport.class).render())
                    .contains(order.id() + ";PAID;35000");
        }
    }

    @Test
    void заказы_из_одного_контекста_не_попадают_в_другой() {
        try (var first = contextWithClock(DEC_31); var second = contextWithClock(DEC_31)) {
            first.getBean(PlaceOrder.class).place(draft());

            assertThat(first.getBean(OrderRepository.class).findAll()).hasSize(1);
            assertThat(second.getBean(OrderRepository.class).findAll()).isEmpty();
        }
    }

    @Test
    void новогодний_промокод_действует_за_минуту_до_полуночи() {
        try (var context = contextWithClock(DEC_31)) {
            Order order = context.getBean(PlaceOrder.class).place(draft().promo(Promo.NEWYEAR15));

            assertThat(order.total().kopecks()).isEqualTo(29_750);
        }
    }

    @Test
    void с_полуночи_просроченный_промокод_отклоняется_до_сохранения() {
        try (var context = contextWithClock(JAN_1)) {
            PlaceOrder place = context.getBean(PlaceOrder.class);

            assertThatThrownBy(() -> place.place(draft().promo(Promo.NEWYEAR15)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Промокод NEWYEAR15 истёк");
            assertThat(context.getBean(OrderRepository.class).findAll()).isEmpty();
        }
    }

    private static AnnotationConfigApplicationContext contextWithClock(Clock clock) {
        var context = new AnnotationConfigApplicationContext();
        context.register(OrderFlowConfig.class);
        context.registerBean("fixedClock", Clock.class, () -> clock, bean -> bean.setPrimary(true));
        context.refresh();
        return context;
    }

    private static Order.Builder draft() {
        return Order.builder()
                .customer(new Customer(new CustomerId("c-1"), "Анна",
                        new Email("anna@example.ru"), "+79000000001"))
                .item("Кружка", 1, rubles(350))
                .delivery(new Pickup());
    }
}
