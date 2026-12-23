package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class PayOrderTest {

    private final Order order = Order.builder()
            .customer(new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001"))
            .item("Кружка", 1, rubles(350))
            .delivery(new Pickup())
            .build(new OrderId("ORD-1"));

    private final OrderRepository orders = mock(OrderRepository.class);
    private final List<OrderEvent> events = new ArrayList<>();
    private final PayOrder payOrder = new PayOrder(orders, events::add);

    @BeforeEach
    void setUp() {
        when(orders.find(order.id())).thenReturn(Optional.of(order));
    }

    @Test
    void успешная_оплата_публикует_одно_событие_с_оплаченным_заказом() {
        payOrder.pay(order.id(), order.total());

        assertThat(order.status()).isEqualTo(OrderStatus.PAID);
        assertThat(events).containsExactly(new OrderPaid(order));
    }

    @Test
    void к_моменту_публикации_заказ_уже_оплачен_и_сохранён() {
        PayOrder payment = new PayOrder(orders, event -> {
            verify(orders).save(order);
            assertThat(order.status()).isEqualTo(OrderStatus.PAID);
            events.add(event);
        });

        payment.pay(order.id(), order.total());

        assertThat(events).hasSize(1);
    }

    @Test
    void при_неверной_сумме_события_нет() {
        assertThatThrownBy(() -> payOrder.pay(order.id(), rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(order.status()).isEqualTo(OrderStatus.NEW);
        assertThat(events).isEmpty();
    }

    @Test
    void для_несуществующего_заказа_события_нет() {
        OrderId missing = new OrderId("ORD-2");
        when(orders.find(missing)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> payOrder.pay(missing, order.total()))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(events).isEmpty();
    }

    @Test
    void повторная_оплата_не_публикует_второе_событие() {
        payOrder.pay(order.id(), order.total());

        assertThatThrownBy(() -> payOrder.pay(order.id(), order.total()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(events).containsExactly(new OrderPaid(order));
    }

    @Test
    void при_ошибке_сохранения_события_нет() {
        IllegalStateException error = new IllegalStateException("Хранилище недоступно");
        doThrow(error).when(orders).save(order);

        assertThatThrownBy(() -> payOrder.pay(order.id(), order.total())).isSameAs(error);

        assertThat(events).isEmpty();
    }
}
