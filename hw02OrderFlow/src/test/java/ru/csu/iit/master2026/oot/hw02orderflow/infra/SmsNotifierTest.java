package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class SmsNotifierTest {

     private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
             new Email("anna@example.ru"), "+79000000001");

     private Order kettleOrder() {
         return Order.builder()
                 .customer(anna)
                 .item("Чайник", 1, rubles(2490))
                 .item("Кружка", 2, rubles(350))
                 .delivery(new CourierDelivery())
                 .build(new OrderId("ORD-1"));
     }

     private String capture(Runnable action) {
         PrintStream original = System.out;
         ByteArrayOutputStream buffer = new ByteArrayOutputStream();
         System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
         try {
             action.run();
         } finally {
             System.setOut(original);
         }
         return buffer.toString(StandardCharsets.UTF_8);
     }

     @Test
     void четыре_события_уходят_sms_на_номер_без_плюса() {
         SmsNotifier notifier = new SmsNotifier(new SmsGatewayClient(0));
         Order order = kettleOrder();

         String out = capture(() -> {
             notifier.orderPlaced(order);
             notifier.orderPaid(order);
             notifier.orderShipped(order);
             notifier.orderCancelled(order, Money.ZERO);
         });

         assertThat(out).contains("[SMS-GW 79000000001] Анна, заказ ORD-1 принят. Сумма: 3490.00 руб.");
         assertThat(out).contains("[SMS-GW 79000000001] Заказ ORD-1 оплачен");
         assertThat(out).contains("[SMS-GW 79000000001] Заказ ORD-1 передан в доставку, срок 3 дн.");
         assertThat(out).contains("[SMS-GW 79000000001] Заказ ORD-1 отменён");
     }

     @Test
     void текст_длиннее_160_обрезается_до_157_и_троеточия() {
         Customer longName = new Customer(new CustomerId("c-9"), "А".repeat(160),
                 new Email("anna@example.ru"), "+79000000001");
         Order order = Order.builder()
                 .customer(longName)
                 .item("Чайник", 1, rubles(2490))
                 .delivery(new CourierDelivery())
                 .build(new OrderId("ORD-1"));
         SmsNotifier notifier = new SmsNotifier(new SmsGatewayClient(0));

         String out = capture(() -> notifier.orderPlaced(order));
         String body = out.substring(out.indexOf("] ") + 2).strip();

         assertThat(body).hasSize(160);
         assertThat(body).endsWith("...");
         assertThat(body.substring(0, 157)).isEqualTo(
                 (longName.name() + ", заказ ORD-1 принят. Сумма: " + order.total()).substring(0, 157));
     }

     @Test
     void таймаут_шлюза_становится_notification_failed_с_причиной() {
         SmsNotifier notifier = new SmsNotifier(new SmsGatewayClient(1));

         assertThatThrownBy(() -> notifier.orderPaid(kettleOrder()))
                 .isInstanceOf(NotificationFailedException.class)
                 .hasCauseInstanceOf(GatewayTimeoutException.class);
     }
}
