package ru.csu.iit.master2026.oot.class06orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.class06orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.class06orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.class06orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.class06orderflow.domain.Email;
import ru.csu.iit.master2026.oot.class06orderflow.domain.Money;
import ru.csu.iit.master2026.oot.class06orderflow.domain.Order;
import ru.csu.iit.master2026.oot.class06orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.class06orderflow.domain.Promo;
import ru.csu.iit.master2026.oot.class06orderflow.infra.InMemoryOrderRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.class06orderflow.domain.Money.rubles;

/** PlaceOrder с каждым видом двойника. Настоящих хранилища и почты нет ни в одном тесте. */
class PlaceOrderTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    /** Пустышка: заполняет параметр конструктора. Вызов — ошибка теста. */
    static final class DummyNotifier implements Notifier {
        public void orderPlaced(Order order) { throw new AssertionError("пустышку вызвали"); }
        public void orderPaid(Order order) { throw new AssertionError("пустышку вызвали"); }
        public void orderShipped(Order order) { throw new AssertionError("пустышку вызвали"); }
        public void orderCancelled(Order order, Money refund) { throw new AssertionError("пустышку вызвали"); }
    }

    /** Заглушка: на nextId — заготовленный номер; что сохраняли, не запоминает. */
    static final class FixedIdRepository implements OrderRepository {
        public OrderId nextId() { return new OrderId("ORD-42"); }
        public void save(Order order) { }
        public Optional<Order> find(OrderId id) { return Optional.empty(); }
        public List<Order> findAll() { return List.of(); }
    }

    @Test
    void фейк_хранилища_и_шпион_уведомлений() {
        InMemoryOrderRepository orders = new InMemoryOrderRepository();
        RecordingNotifier notifier = new RecordingNotifier();

        Order order = new PlaceOrder(orders, notifier).place(Order.builder()
                .customer(anna).item("Чайник", 1, rubles(2490)).delivery(new CourierDelivery()));

        assertThat(orders.find(order.id())).contains(order);
        assertThat(notifier.events).containsExactly("placed ORD-1");
    }

    @Test
    void заглушка_выдаёт_номер_заказа() {
        RecordingNotifier notifier = new RecordingNotifier();

        Order order = new PlaceOrder(new FixedIdRepository(), notifier).place(Order.builder()
                .customer(anna).item("Чайник", 1, rubles(2490)).delivery(new CourierDelivery()));

        assertThat(order.id()).isEqualTo(new OrderId("ORD-42"));
        assertThat(notifier.events).containsExactly("placed ORD-42");
    }

    @Test
    void новогодний_промокод_действует() {
        // Тест-бомба: 1 января 2027 года он упадёт, хотя код никто не трогал.
        // А тест «истёкший промокод отклоняется» не написать вовсе: дата — LocalDate.now() внутри place
        RecordingNotifier notifier = new RecordingNotifier();

        new PlaceOrder(new InMemoryOrderRepository(), notifier).place(Order.builder()
                .customer(anna).item("Чайник", 1, rubles(2490)).delivery(new CourierDelivery())
                .promo(Promo.NEWYEAR15));

        assertThat(notifier.events).containsExactly("placed ORD-1");
    }

    @Test
    void пустышка_пустой_заказ_не_оформлен_уведомлять_некого() {
        PlaceOrder placeOrder = new PlaceOrder(new FixedIdRepository(), new DummyNotifier());

        assertThatThrownBy(() -> placeOrder.place(Order.builder()
                .customer(anna).delivery(new CourierDelivery())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Заказ не может быть пустым");
    }
}
