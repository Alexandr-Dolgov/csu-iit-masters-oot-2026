package ru.csu.iit.master2026.oot.hw01orderflow.domain;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

class OrderTest {

    private final OrderId id = new OrderId("ORD-1");
    private final Customer customer = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");
    private final List<OrderItem> items = List.of(
            new OrderItem("Чайник", 1, rubles(2490)),
            new OrderItem("Кружка", 2, rubles(350)));

    @Test
    void пустой_заказ_создать_нельзя() {
        assertThatThrownBy(() -> Order.builder().customer(customer).items(List.of()).delivery(new CourierDelivery()).build(id))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("пустым");
    }

    @Test
    void без_доставки_не_собрать() {
        var draft = Order.builder().customer(customer).items(items);

        assertThatThrownBy(() -> draft.build(id))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Не указана доставка");
    }

    @Test
    void строитель_собирает_по_шагам() {
        var order = Order.builder()
                .customer(customer)
                .item("Чайник", 1, rubles(2490))
                .item("Кружка", 2, rubles(350))
                .delivery(new CourierDelivery())
                .insured()
                .build(id);

        assertThat(order.total()).isEqualTo(new Money(359_470));
    }

    @Test
    void сумма_складывается_из_товаров_и_доставки() {
        var order = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).build(id);

        assertThat(order.total()).isEqualTo(rubles(3490));
    }

    @Test
    void самовывоз_бесплатный() {
        var order = Order.builder().customer(customer).items(items).delivery(new Pickup()).build(id);

        assertThat(order.total()).isEqualTo(rubles(3190));
    }

    @Test
    void страховка_3_процента_от_всей_суммы() {
        var order = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).insured().build(id);

        assertThat(order.total()).isEqualTo(new Money(359_470));
    }

    @Test
    void промокод_действует_только_на_товары() {
        var laptop = List.of(new OrderItem("Ноутбук", 1, rubles(64990)));
        var order = Order.builder().customer(customer).items(laptop).delivery(new ExpressDelivery()).promo(Promo.SAVE10).build(id);

        assertThat(order.total()).isEqualTo(rubles(58491 + 500));
    }

    @Test
    void save500_не_действует_до_3000() {
        var mug = List.of(new OrderItem("Кружка", 1, rubles(350)));
        var order = Order.builder().customer(customer).items(mug).delivery(new CourierDelivery()).promo(Promo.SAVE500).build(id);

        assertThat(order.total()).isEqualTo(rubles(350 + 300));
    }

    @Test
    void позиции_нельзя_удалить_снаружи() {
        var order = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).build(id);

        assertThatThrownBy(() -> {
            var iterator = order.iterator();
            iterator.next();
            iterator.remove();
        }).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void изменение_исходного_списка_не_меняет_заказ() {
        var source = new ArrayList<>(items);
        var order = Order.builder().customer(customer).items(source).delivery(new CourierDelivery()).build(id);

        source.clear();

        assertThat(order).hasSize(2);
    }

    @Test
    void позиции_обходятся_в_for_each() {
        var order = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).build(id);
        int quantity = 0;

        for (OrderItem item : order) {
            quantity += item.quantity();
        }

        assertThat(quantity).isEqualTo(3);
    }

    @Test
    void оплаченный_заказ_отправляется() {
        var order = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).build(id);
        order.pay();
        order.ship();

        assertThat(order.status()).isEqualTo(OrderStatus.SHIPPED);
    }

    @Test
    void неоплаченный_заказ_отправить_нельзя() {
        var order = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).build(id);

        assertThatThrownBy(order::ship)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void дважды_оплатить_нельзя() {
        var order = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).build(id);
        order.pay();

        assertThatThrownBy(order::pay)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void отправленный_заказ_отменить_нельзя() {
        var order = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).build(id);
        order.pay();
        order.ship();

        assertThatThrownBy(order::cancel)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void отменённый_заказ_оплатить_нельзя() {
        var order = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).build(id);
        order.cancel();

        assertThatThrownBy(order::pay)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нельзя оплатить заказ в статусе CANCELLED");
    }

    @Test
    void заказы_равны_по_идентификатору() {
        var a = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).build(id);
        var b = Order.builder().customer(customer).items(items).delivery(new ExpressDelivery()).build(id);

        assertThat(a).isEqualTo(b);
    }

    @Test
    void новый_заказ_приостанавливается_и_возвращается_в_NEW() {
        var order = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).build(id);

        order.hold();

        assertThat(String.valueOf(order.status())).isEqualTo("ON_HOLD");
        assertThat(order.status().paid()).isFalse();

        order.resume();

        assertThat(order.status()).isEqualTo(OrderStatus.NEW);
    }

    @Test
    void оплаченный_заказ_приостанавливается_остаётся_оплаченным_и_возвращается_в_PAID() {
        var order = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).build(id);
        order.pay();

        order.hold();

        assertThat(String.valueOf(order.status())).isEqualTo("ON_HOLD");
        assertThat(order.status().paid()).isTrue();

        order.resume();

        assertThat(order.status()).isEqualTo(OrderStatus.PAID);
        order.ship();
        assertThat(order.status()).isEqualTo(OrderStatus.SHIPPED);
    }

    @Test
    void в_ON_HOLD_нельзя_оплатить_отправить_или_приостановить_повторно() {
        var fromNew = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).build(id);
        fromNew.hold();

        assertThatThrownBy(fromNew::pay).isInstanceOf(IllegalStateException.class);
        assertThat(String.valueOf(fromNew.status())).isEqualTo("ON_HOLD");
        assertThatThrownBy(fromNew::ship).isInstanceOf(IllegalStateException.class);
        assertThat(String.valueOf(fromNew.status())).isEqualTo("ON_HOLD");
        assertThatThrownBy(fromNew::hold).isInstanceOf(IllegalStateException.class);
        assertThat(String.valueOf(fromNew.status())).isEqualTo("ON_HOLD");

        var fromPaid = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).build(id);
        fromPaid.pay();
        fromPaid.hold();

        assertThatThrownBy(fromPaid::pay).isInstanceOf(IllegalStateException.class);
        assertThat(String.valueOf(fromPaid.status())).isEqualTo("ON_HOLD");
        assertThatThrownBy(fromPaid::ship).isInstanceOf(IllegalStateException.class);
        assertThat(String.valueOf(fromPaid.status())).isEqualTo("ON_HOLD");
        assertThatThrownBy(fromPaid::hold).isInstanceOf(IllegalStateException.class);
        assertThat(String.valueOf(fromPaid.status())).isEqualTo("ON_HOLD");
    }

    @Test
    void запрещённые_hold_и_resume_бросают_исключение_и_не_меняют_статус() {
        var newOrder = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).build(id);
        assertThatThrownBy(newOrder::resume).isInstanceOf(IllegalStateException.class);
        assertThat(newOrder.status()).isEqualTo(OrderStatus.NEW);

        var paidOrder = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).build(id);
        paidOrder.pay();
        assertThatThrownBy(paidOrder::resume).isInstanceOf(IllegalStateException.class);
        assertThat(paidOrder.status()).isEqualTo(OrderStatus.PAID);

        var shippedOrder = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).build(id);
        shippedOrder.pay();
        shippedOrder.ship();
        assertThatThrownBy(shippedOrder::hold).isInstanceOf(IllegalStateException.class);
        assertThat(shippedOrder.status()).isEqualTo(OrderStatus.SHIPPED);
        assertThatThrownBy(shippedOrder::resume).isInstanceOf(IllegalStateException.class);
        assertThat(shippedOrder.status()).isEqualTo(OrderStatus.SHIPPED);

        var cancelledOrder = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).build(id);
        cancelledOrder.cancel();
        assertThatThrownBy(cancelledOrder::hold).isInstanceOf(IllegalStateException.class);
        assertThat(cancelledOrder.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThatThrownBy(cancelledOrder::resume).isInstanceOf(IllegalStateException.class);
        assertThat(cancelledOrder.status()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void приостановленный_заказ_можно_отменить() {
        var fromNew = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).build(id);
        fromNew.hold();
        fromNew.cancel();
        assertThat(fromNew.status()).isEqualTo(OrderStatus.CANCELLED);

        var fromPaid = Order.builder().customer(customer).items(items).delivery(new CourierDelivery()).build(id);
        fromPaid.pay();
        fromPaid.hold();
        fromPaid.cancel();
        assertThat(fromPaid.status()).isEqualTo(OrderStatus.CANCELLED);
    }
}
