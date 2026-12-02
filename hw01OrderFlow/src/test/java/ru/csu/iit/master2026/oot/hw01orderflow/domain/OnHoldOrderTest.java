package ru.csu.iit.master2026.oot.hw01orderflow.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

class OnHoldOrderTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    private Order order() {
        return Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));
    }

    @Test
    void из_new_пауза_и_возврат() {
        Order order = order();

        order.hold();

        assertThat(order.status()).isEqualTo(OrderStatus.ON_HOLD);
        assertThat(String.valueOf(order.status())).isEqualTo("ON_HOLD");
        assertThat(order.paid()).isFalse();

        order.resume();

        assertThat(order.status()).isEqualTo(OrderStatus.NEW);
    }

    @Test
    void из_paid_пауза_остаётся_оплаченной() {
        Order order = order();
        order.pay();

        order.hold();

        assertThat(order.status()).isEqualTo(OrderStatus.ON_HOLD);
        assertThat(order.paid()).isTrue();

        order.resume();

        assertThat(order.status()).isEqualTo(OrderStatus.PAID);
        order.ship();
        assertThat(order.status()).isEqualTo(OrderStatus.SHIPPED);
    }

    @Test
    void запрещённые_переходы_не_меняют_статус() {
        Order shipped = order();
        shipped.pay();
        shipped.ship();
        assertThatThrownBy(shipped::hold).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(shipped::resume).isInstanceOf(IllegalStateException.class);
        assertThat(shipped.status()).isEqualTo(OrderStatus.SHIPPED);

        Order cancelled = order();
        cancelled.cancel();
        assertThatThrownBy(cancelled::hold).isInstanceOf(IllegalStateException.class);
        assertThat(cancelled.status()).isEqualTo(OrderStatus.CANCELLED);

        Order held = order();
        held.hold();
        assertThatThrownBy(held::hold).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(held::pay).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(held::ship).isInstanceOf(IllegalStateException.class);
        assertThat(held.status()).isEqualTo(OrderStatus.ON_HOLD);
        assertThat(held.paid()).isFalse();
    }

    @Test
    void из_паузы_можно_отменить() {
        Order unpaid = order();
        unpaid.hold();
        unpaid.cancel();
        assertThat(unpaid.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThatThrownBy(unpaid::resume).isInstanceOf(IllegalStateException.class);
        assertThat(unpaid.status()).isEqualTo(OrderStatus.CANCELLED);

        Order paid = order();
        paid.pay();
        paid.hold();
        paid.cancel();
        assertThat(paid.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(paid.paid()).isFalse();
    }
}
