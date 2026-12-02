
package ru.csu.iit.master2026.oot.hw01orderflow.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

class OrderReturnTest {

    private final OrderId id = new OrderId("ORD-1");

    private final Customer customer = new Customer(
            new CustomerId("c-1"),
            "Анна",
            new Email("anna@example.ru"),
            "+79000000001"
    );

    private Order createOrder() {
        return Order.builder()
                .customer(customer)
                .item("Ноутбук", 1, rubles(64990))
                .delivery(new CourierDelivery())
                .build(id);
    }

    @Test
    void отправленный_заказ_можно_вернуть() {
        Order order = createOrder();
        order.pay();
        order.ship();

        order.returnOrder();

        assertThat(order.status()).isEqualTo(OrderStatus.RETURNED);
    }

    @Test
    void возвращённый_заказ_не_считается_оплаченным() {
        Order order = createOrder();
        order.pay();
        order.ship();
        order.returnOrder();

        assertThat(order.status()).isEqualTo(OrderStatus.RETURNED);
        assertThat(order.status().paid()).isFalse();
    }

    @Test
    void новый_заказ_вернуть_нельзя() {
        Order order = createOrder();

        assertThatThrownBy(order::returnOrder)
                .isInstanceOf(IllegalStateException.class);

        assertThat(order.status()).isEqualTo(OrderStatus.NEW);
    }

    @Test
    void оплаченный_заказ_вернуть_нельзя() {
        Order order = createOrder();
        order.pay();

        assertThatThrownBy(order::returnOrder)
                .isInstanceOf(IllegalStateException.class);

        assertThat(order.status()).isEqualTo(OrderStatus.PAID);
    }

    @Test
    void возвращённый_заказ_нельзя_вернуть_повторно() {
        Order order = createOrder();
        order.pay();
        order.ship();
        order.returnOrder();

        assertThatThrownBy(order::returnOrder)
                .isInstanceOf(IllegalStateException.class);

        assertThat(order.status()).isEqualTo(OrderStatus.RETURNED);
    }

    @Test
    void возвращённый_заказ_нельзя_оплатить() {
        Order order = createOrder();
        order.pay();
        order.ship();
        order.returnOrder();

        assertThatThrownBy(order::pay)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нельзя оплатить заказ в статусе RETURNED");

        assertThat(order.status()).isEqualTo(OrderStatus.RETURNED);
    }

    @Test
    void возвращённый_заказ_нельзя_отправить() {
        Order order = createOrder();
        order.pay();
        order.ship();
        order.returnOrder();

        assertThatThrownBy(order::ship)
                .isInstanceOf(IllegalStateException.class);

        assertThat(order.status()).isEqualTo(OrderStatus.RETURNED);
    }

    @Test
    void возвращённый_заказ_нельзя_отменить() {
        Order order = createOrder();
        order.pay();
        order.ship();
        order.returnOrder();

        assertThatThrownBy(order::cancel)
                .isInstanceOf(IllegalStateException.class);

        assertThat(order.status()).isEqualTo(OrderStatus.RETURNED);
    }
}
