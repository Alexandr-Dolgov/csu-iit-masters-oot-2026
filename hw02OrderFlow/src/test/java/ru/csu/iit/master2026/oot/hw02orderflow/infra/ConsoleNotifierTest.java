package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ConsoleNotifierTest {

    private final Customer anna = new Customer(
            new CustomerId("c-1"),
            "Анна",
            new Email("anna@example.ru"),
            "+79000000001"
    );

    @Test
    void sms_отправляется_при_превышении_порога() {
        ChannelRule rule = new SmsForLargeOrders(Money.rubles(10_000));

        assertThat(rule.deliver(createOrder(10_000), "Текст")).isFalse();
        assertThat(rule.deliver(createOrder(10_001), "Текст")).isTrue();
    }

    @Test
    void sms_отправляется_только_выбранным_клиентам() {
        Order order = createOrder(3490);

        ChannelRule selected = new SmsForCustomers(Set.of(anna.id()));
        ChannelRule others = new SmsForCustomers(Set.of());

        assertThat(selected.deliver(order, "Текст")).isTrue();
        assertThat(others.deliver(order, "Текст")).isFalse();
    }

    @Test
    void цепочка_останавливается_после_первого_успеха() {
        ChannelRule first = mock(ChannelRule.class);
        ChannelRule second = mock(ChannelRule.class);
        ChannelRule third = mock(ChannelRule.class);

        when(first.deliver(any(), anyString())).thenReturn(false);
        when(second.deliver(any(), anyString())).thenReturn(true);

        ConsoleNotifier notifier = new ConsoleNotifier(List.of(first, second, third));

        Order order = createOrder(3490);
        notifier.orderPlaced(order);

        verify(first).deliver(eq(order), anyString());
        verify(second).deliver(eq(order), anyString());
        verifyNoInteractions(third);
    }

    @Test
    void отсутствие_подходящего_правила_вызывает_исключение() {
        ConsoleNotifier notifier = new ConsoleNotifier(List.of(new SmsForLargeOrders(Money.rubles(10_000))));

        assertThatThrownBy(() -> notifier.orderPlaced(createOrder(3490)))
                .isInstanceOf(IllegalStateException.class);
    }

    private Order createOrder(long price) {
        return Order.builder()
                .customer(anna)
                .item("Товар", 1, Money.rubles(price))
                .delivery(new Pickup())
                .build(new OrderId("ORD-1"));
    }
}