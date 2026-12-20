package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.SmsNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

class RetryingNotifierTest {

    private final Order order = Order.builder()
            .customer(new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001"))
            .item("Чайник", 1, Money.rubles(2990))
            .delivery(new ExpressDelivery())
            .build(new OrderId("ORD-1"));

    private final Notifier inner = mock(Notifier.class);
    private final Notifier notifier = new RetryingNotifier(inner, 3);
    private final NotificationFailedException failure = new NotificationFailedException("Сбой", null);

    @Test
    void успешное_уведомление_не_повторяется() {
        notifier.orderPlaced(order);

        verify(inner).orderPlaced(order);
        verifyNoMoreInteractions(inner);
    }

    @Test
    void после_успешной_второй_попытки_останавливается() {
        doThrow(failure).doNothing().when(inner).orderPaid(order);

        notifier.orderPaid(order);

        verify(inner, times(2)).orderPaid(order);
    }

    @Test
    void при_повторе_отмены_сохраняет_сумму_возврата() {
        Money refund = order.total();
        doThrow(failure, failure).doNothing().when(inner).orderCancelled(order, refund);

        notifier.orderCancelled(order, refund);

        verify(inner, times(3)).orderCancelled(order, refund);
    }

    @Test
    void после_трёх_неудач_пробрасывает_последнее_исключение() {
        NotificationFailedException last = new NotificationFailedException("Последний сбой", null);
        doThrow(failure, failure, last).when(inner).orderShipped(order);

        assertThatThrownBy(() -> notifier.orderShipped(order)).isSameAs(last);
        verify(inner, times(3)).orderShipped(order);
    }

    @Test
    void при_лимите_один_первая_попытка_единственная() {
        Notifier single = new RetryingNotifier(inner, 1);
        doThrow(failure).when(inner).orderPlaced(order);

        assertThatThrownBy(() -> single.orderPlaced(order)).isSameAs(failure);
        verify(inner).orderPlaced(order);
    }

    @Test
    void другое_исключение_пробрасывается_без_повтора() {
        IllegalStateException error = new IllegalStateException();
        doThrow(error).when(inner).orderPaid(order);

        assertThatThrownBy(() -> notifier.orderPaid(order)).isSameAs(error);
        verify(inner).orderPaid(order);
    }

    @Test
    void лимит_попыток_должен_быть_положительным() {
        assertThatThrownBy(() -> new RetryingNotifier(inner, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RetryingNotifier(inner, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void при_сбое_каждого_второго_вызова_три_смс_доходят_за_пять_попыток() throws GatewayTimeoutException {
        SmsGatewayClient gateway = spy(new SmsGatewayClient(2));
        Notifier sms = new RetryingNotifier(new SmsNotifier(gateway), 3);

        sms.orderPlaced(order);
        sms.orderPaid(order);
        sms.orderShipped(order);

        verify(gateway).submit(new SmsMessage("79000000001", "Анна, заказ ORD-1 принят. Сумма: 3490.00 руб."));
        verify(gateway, times(2)).submit(new SmsMessage("79000000001", "Заказ ORD-1 оплачен"));
        verify(gateway, times(2)).submit(new SmsMessage("79000000001", "Заказ ORD-1 передан в доставку, срок 1 дн."));
        verifyNoMoreInteractions(gateway);
    }
}
