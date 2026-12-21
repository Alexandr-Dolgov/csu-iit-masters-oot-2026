package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class AuditingOrderRepositoryTest {

    private final OrderRepository inner = mock(OrderRepository.class);
    private final List<String> lines = new ArrayList<>();
    private final OrderRepository orders = new AuditingOrderRepository(inner, TestClocks.DEC_10, lines::add);
    private final IllegalStateException failure = new IllegalStateException("Хранилище недоступно");
    private final OrderId id = new OrderId("ORD-1");
    private final Order order = Order.builder()
            .customer(new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001"))
            .item("Кружка", 1, rubles(350))
            .delivery(new Pickup())
            .build(id);

    @Test
    void номер_заказа_возвращается_и_записывается_в_журнал() {
        when(inner.nextId()).thenReturn(id);

        assertThat(orders.nextId()).isSameAs(id);
        assertThat(lines).containsExactly("2026-12-10 10:00:00 nextId ORD-1");
    }

    @Test
    void статус_фиксируется_при_каждом_сохранении() {
        orders.save(order);
        order.pay();
        orders.save(order);

        verify(inner, times(2)).save(order);
        assertThat(lines).containsExactly(
                "2026-12-10 10:00:00 save ORD-1 NEW",
                "2026-12-10 10:00:00 save ORD-1 PAID");
    }

    @Test
    void поиск_различает_найденный_и_отсутствующий_заказы() {
        OrderId missing = new OrderId("ORD-9");
        when(inner.find(id)).thenReturn(Optional.of(order));
        when(inner.find(missing)).thenReturn(Optional.empty());

        assertThat(orders.find(id)).contains(order);
        assertThat(orders.find(missing)).isEmpty();
        assertThat(lines).containsExactly(
                "2026-12-10 10:00:00 find ORD-1 found",
                "2026-12-10 10:00:00 find ORD-9 missing");
    }

    @Test
    void журнал_содержит_размер_списка_включая_пустой() {
        List<Order> saved = List.of(order);
        when(inner.findAll()).thenReturn(List.of()).thenReturn(saved);

        assertThat(orders.findAll()).isEmpty();
        assertThat(orders.findAll()).isSameAs(saved);
        assertThat(lines).containsExactly(
                "2026-12-10 10:00:00 findAll 0",
                "2026-12-10 10:00:00 findAll 1");
    }

    @Test
    void ошибка_получения_номера() {
        when(inner.nextId()).thenThrow(failure);

        assertThatThrownBy(orders::nextId).isSameAs(failure);
        assertThat(lines).containsExactly("2026-12-10 10:00:00 nextId failed");
    }

    @Test
    void ошибка_сохранения() {
        doThrow(failure).when(inner).save(order);

        assertThatThrownBy(() -> orders.save(order)).isSameAs(failure);
        assertThat(lines).containsExactly("2026-12-10 10:00:00 save ORD-1 failed");
    }

    @Test
    void ошибка_поиска_отличается_от_отсутствия_заказа() {
        when(inner.find(id)).thenThrow(failure);

        assertThatThrownBy(() -> orders.find(id)).isSameAs(failure);
        assertThat(lines).containsExactly("2026-12-10 10:00:00 find ORD-1 failed");
    }

    @Test
    void ошибка_получения_истории() {
        when(inner.findAll()).thenThrow(failure);

        assertThatThrownBy(orders::findAll).isSameAs(failure);
        assertThat(lines).containsExactly("2026-12-10 10:00:00 findAll failed");
    }
}
