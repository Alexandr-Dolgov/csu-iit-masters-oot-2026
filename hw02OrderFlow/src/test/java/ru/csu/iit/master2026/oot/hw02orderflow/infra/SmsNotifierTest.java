package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class SmsNotifierTest {

    private static final String PLACED_SUFFIX = ", заказ ORD-1 принят. Сумма: 3490.00 руб.";

    private final SmsGatewayClient gateway = mock(SmsGatewayClient.class);
    private final SmsNotifier notifier = new SmsNotifier(gateway);
    private final Order order = orderFor("Анна");

    @Test
    void при_оформлении_отправляет_имя_и_сумму_на_номер_без_плюса() throws GatewayTimeoutException {
        notifier.orderPlaced(order);

        verifySms("Анна" + PLACED_SUFFIX);
    }

    @Test
    void сообщает_об_оплате() throws GatewayTimeoutException {
        notifier.orderPaid(order);

        verifySms("Заказ ORD-1 оплачен");
    }

    @Test
    void при_отправке_указывает_срок_доставки() throws GatewayTimeoutException {
        notifier.orderShipped(order);

        verifySms("Заказ ORD-1 передан в доставку, срок 1 дн.");
    }

    @Test
    void сообщает_об_отмене() throws GatewayTimeoutException {
        notifier.orderCancelled(order, Money.ZERO);

        verifySms("Заказ ORD-1 отменён");
    }

    @Test
    void текст_ровно_из_160_символов_остаётся_без_изменений() throws GatewayTimeoutException {
        String name = "А".repeat(160 - PLACED_SUFFIX.length());

        notifier.orderPlaced(orderFor(name));

        verifySms(name + PLACED_SUFFIX);
    }

    @Test
    void из_161_символа_оставляет_первые_157_и_добавляет_троеточие() throws GatewayTimeoutException {
        String name = "А".repeat(161 - PLACED_SUFFIX.length());

        notifier.orderPlaced(orderFor(name));

        verifySms((name + PLACED_SUFFIX).substring(0, 157) + "...");
    }

    @Test
    void при_таймауте_сохраняет_исходное_исключение() throws GatewayTimeoutException {
        GatewayTimeoutException timeout = new GatewayTimeoutException("Шлюз не ответил");
        when(gateway.submit(any())).thenThrow(timeout);

        assertThatThrownBy(() -> notifier.orderPaid(order))
                .isInstanceOf(NotificationFailedException.class)
                .hasCauseReference(timeout);
    }

    private void verifySms(String text) throws GatewayTimeoutException {
        verify(gateway).submit(new SmsMessage("79000000001", text));
        verifyNoMoreInteractions(gateway);
    }

    private static Order orderFor(String name) {
        Customer customer = new Customer(new CustomerId("c-1"), name,
                new Email("anna@example.ru"), "+79000000001");
        return Order.builder()
                .customer(customer)
                .item("Чайник", 1, Money.rubles(2990))
                .delivery(new ExpressDelivery())
                .build(new OrderId("ORD-1"));
    }
}
