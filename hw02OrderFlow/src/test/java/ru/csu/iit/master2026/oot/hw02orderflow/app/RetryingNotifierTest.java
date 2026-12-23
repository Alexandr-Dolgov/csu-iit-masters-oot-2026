package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.SmsNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class RetryingNotifierTest {

    private static Order order() {
        Customer customer = new Customer(new CustomerId("c-1"), "Анна",
                new Email("a@b.ru"), "+79000000001");
        return Order.builder()
                .customer(customer)
                .item("Товар", 1, rubles(3490))
                .delivery(new Pickup())
                .build(new OrderId("ORD-1"));
    }

    @Test
    void пример_из_условия_три_уведомления_пять_вызовов() throws Exception {
        // Шлюз падает на каждом втором вызове. Проверяем через verify: 5 вызовов submit.
        SmsGatewayClient gateway = mock(SmsGatewayClient.class);
        when(gateway.submit(any()))
                .thenReturn("MSG-1")
                .thenThrow(new GatewayTimeoutException("timeout"))
                .thenReturn("MSG-2")
                .thenThrow(new GatewayTimeoutException("timeout"))
                .thenReturn("MSG-3");

        RetryingNotifier notifier = new RetryingNotifier(new SmsNotifier(gateway), 3);
        Order o = order();
        notifier.orderPlaced(o);
        notifier.orderPaid(o);
        notifier.orderShipped(o);

        verify(gateway, times(5)).submit(any());
    }

    @Test
    void maxAttempts_меньше_единицы_исключение() {
        assertThatThrownBy(() -> new RetryingNotifier(mock(Notifier.class), 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void не_NotificationFailedException_пробрасывается_сразу() {
        Notifier failing = new Notifier() {
            @Override public void orderPlaced(Order o) { throw new IllegalStateException("boom"); }
            @Override public void orderPaid(Order o) {}
            @Override public void orderShipped(Order o) {}
            @Override public void orderCancelled(Order o, Money r) {}
        };
        RetryingNotifier notifier = new RetryingNotifier(failing, 3);

        assertThatThrownBy(() -> notifier.orderPlaced(order()))
                .isInstanceOf(IllegalStateException.class);
    }
}