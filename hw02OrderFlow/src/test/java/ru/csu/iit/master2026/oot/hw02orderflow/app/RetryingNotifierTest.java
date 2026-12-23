package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.SmsNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class RetryingNotifierTest {

    private final Order order = Order.builder()
            .customer(new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001"))
            .item("Чайник", 1, rubles(2490))
            .item("Кружка", 2, rubles(350))
            .delivery(new CourierDelivery())
            .build(new OrderId("ORD-1"));

    @Test
    void max_attemps_меньше_единицы_запрещен() {
        assertThatThrownBy(() -> new RetryingNotifier(new RecordingNotifier(), 0))
        .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void три_уведомления_доходят_шлюз_падает_каждый_второй_раз() {
        SmsGatewayClient gateway = new SmsGatewayClient(2);
        Notifier notifier = new RetryingNotifier(new SmsNotifier(gateway), 3);

        notifier.orderPaid(order);
        notifier.orderPaid(order);
        notifier.orderPaid(order);
    }

    @Test
    void после_последней_неудачи_исключение_пробрасывается() {
        Notifier alwaysFails = new FailingNotifier(new NotificationFailedException("нет связи", null));
        Notifier notifier = new RetryingNotifier(alwaysFails, 3);

        assertThatThrownBy(() -> notifier.orderPaid(order))
                .isInstanceOf(NotificationFailedException.class)
                .hasMessage("нет связи");
        assertThat(((FailingNotifier) alwaysFails).calls).isEqualTo(3);
    }


    @Test
    void чужое_исключение_не_повторяется() {
        FailingNotifier boom = new FailingNotifier(new IllegalStateException("сломалось"));
        Notifier notifier = new RetryingNotifier(boom, 3);

        assertThatThrownBy(() -> notifier.orderPaid(order))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("сломалось");
        assertThat(boom.calls).isEqualTo(1);
    }
     /** Нотификатор, который всегда бросает заданное исключение и считает вызовы. */
     private static final class FailingNotifier implements Notifier {
         private final RuntimeException error;
         private int calls;

         private FailingNotifier(RuntimeException error) {
             this.error = error;
         }

         @Override
         public void orderPlaced(Order order) {
             fail();
         }

         @Override
         public void orderPaid(Order order) {
             fail();
         }

         @Override
         public void orderShipped(Order order) {
             fail();
         }

         @Override
         public void orderCancelled(Order order, Money refund) {
             fail();
         }

         private void fail() {
             calls++;
             throw error;
         }
     }
}
