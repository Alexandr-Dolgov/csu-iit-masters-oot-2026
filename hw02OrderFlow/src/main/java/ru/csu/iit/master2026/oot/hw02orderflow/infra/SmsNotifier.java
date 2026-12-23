package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;

import java.util.Objects;

/**
 * Адаптер между интерфейсом Notifier и SMS-шлюзом.
 */
public class SmsNotifier implements Notifier {

    private final SmsGatewayClient gateway;

    public SmsNotifier(SmsGatewayClient gateway) {
        this.gateway = Objects.requireNonNull(gateway, "gateway не должен быть null");
    }

    @Override
    public void orderPlaced(Order order) {
        String text = order.customer().name()
                + ", заказ " + order.id()
                + " принят. Сумма: " + order.total();

        send(order, text);
    }

    @Override
    public void orderPaid(Order order) {
        send(order, "Заказ " + order.id() + " оплачен");
    }

    @Override
    public void orderShipped(Order order) {
        send(order, "Заказ " + order.id()
                + " передан в доставку, срок "
                + order.delivery().days() + " дн.");
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        send(order, "Заказ " + order.id() + " отменён");
    }

    /**
     * Подготавливает SMS и отправляет его через шлюз.
     */
    private void send(Order order, String text) {
        String phone = order.customer().phone();

        if (phone.startsWith("+")) {
            phone = phone.substring(1);
        }

        if (text.length() > SmsMessage.MAX_LENGTH) {
            text = text.substring(0, SmsMessage.MAX_LENGTH - 3) + "...";
        }

        SmsMessage message = new SmsMessage(phone, text);

        try {
            gateway.submit(message);
        } catch (GatewayTimeoutException e) {
            throw new NotificationFailedException(
                    "Не удалось отправить SMS для заказа " + order.id(), e);
        }
    }
}
