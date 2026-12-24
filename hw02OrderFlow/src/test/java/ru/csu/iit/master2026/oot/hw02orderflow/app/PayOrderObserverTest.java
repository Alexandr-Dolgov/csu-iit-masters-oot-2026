package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

class PayOrderObserverTest {

    private  final Customer anna = new Customer(
            new CustomerId("c-1"),
            "Анна",
            new Email("anna@example.ru"),
            "+79000000001"
    );

    @Test
    void оплата_публикует_событие_без_spring() {

        // подготовка заказа
        Order order = Order.builder()
                .customer(anna)
                .item("Ноутбук", 1, Money.rubles(64990))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));

        // имитация хранилища
        OrderRepository orders = mock(OrderRepository.class);

        when(orders.find(order.id())).thenReturn(Optional.of(order));

        // список опубликованных событий
        List<OrderEvent> publishedEvents = new ArrayList<>();

        // интерейс через ссылку на метод
        OrderEvents events = publishedEvents::add;

        // сценарий оплаты
        PayOrder payOrder = new PayOrder(orders, events);

        // оплата
        payOrder.pay(order.id(), Money.rubles(64990));

        // проверка сохранён ли заказ
        verify(orders).save(order);

        // проверка публикации события
        assertThat(publishedEvents).hasSize(1).first().isInstanceOf(OrderPaid.class);

        OrderPaid event = (OrderPaid) publishedEvents.get(0);

        assertThat(event.order()).isSameAs(order);
    }
}
