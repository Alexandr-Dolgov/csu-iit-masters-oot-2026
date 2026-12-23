package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import ru.csu.iit.master2026.oot.hw02orderflow.config.TestConfig;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryAuditLog;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

/** Прокси с журналом: каждый вызов хранилища пишет строку с временем по часам из контекста. */
class AuditingOrderRepositoryTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    private AnnotationConfigApplicationContext context;
    private OrderRepository orders;
    private InMemoryAuditLog log;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigApplicationContext(TestConfig.class);
        orders = context.getBean(OrderRepository.class);
        log = (InMemoryAuditLog) context.getBean(AuditLog.class);
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    private Order draft(String id) {
        return Order.builder()
                .customer(anna).item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(new OrderId(id));
    }

    @Test
    void каждый_вызов_пишет_строку_с_временем_по_часам() {
        OrderId id = orders.nextId();
        Order order = draft(id.value());
        orders.save(order);
        orders.find(id);
        orders.find(new OrderId("ORD-9"));
        orders.findAll();

        assertThat(log.lines()).containsExactly(
                "2026-12-22 00:00:00 nextId ORD-1",
                "2026-12-22 00:00:00 save ORD-1 NEW",
                "2026-12-22 00:00:00 find ORD-1 found",
                "2026-12-22 00:00:00 find ORD-9 missing",
                "2026-12-22 00:00:00 findAll 1");
    }

    @Test
    void save_пишет_текущий_статус_заказа() {
        Order order = draft("ORD-1");
        order.pay();

        orders.save(order);

        assertThat(log.lines()).containsExactly("2026-12-22 00:00:00 save ORD-1 PAID");
    }

    @Test
    void findAll_пишет_сколько_заказов() {
        PlaceOrder placeOrder = context.getBean(PlaceOrder.class);
        for (int i = 0; i < 3; i++) {
            placeOrder.place(Order.builder()
                    .customer(anna).item("Чайник", 1, rubles(2490))
                    .delivery(new CourierDelivery()));
        }

        assertThat(orders.findAll()).hasSize(3);
        assertThat(log.lines().getLast()).isEqualTo("2026-12-22 00:00:00 findAll 3");
    }

    @Test
    void исключение_inner_пишется_как_failed_и_пробрасывается() {
        AuditingOrderRepository failing = new AuditingOrderRepository(
                new FailingRepository(), context.getBean(Clock.class), log);
        Order order = draft("ORD-1");

        assertThatThrownBy(failing::nextId).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> failing.save(order)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> failing.find(new OrderId("ORD-1")))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(failing::findAll).isInstanceOf(IllegalStateException.class);

        assertThat(log.lines()).containsExactly(
                "2026-12-22 00:00:00 nextId failed",
                "2026-12-22 00:00:00 save ORD-1 failed",
                "2026-12-22 00:00:00 find ORD-1 failed",
                "2026-12-22 00:00:00 findAll failed");
    }

    private static final class FailingRepository implements OrderRepository {

        @Override
        public OrderId nextId() {
            throw new IllegalStateException("boom");
        }

        @Override
        public void save(Order order) {
            throw new IllegalStateException("boom");
        }

        @Override
        public Optional<Order> find(OrderId id) {
            throw new IllegalStateException("boom");
        }

        @Override
        public List<Order> findAll() {
            throw new IllegalStateException("boom");
        }
    }
}
