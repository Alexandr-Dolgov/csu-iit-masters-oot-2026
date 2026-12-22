package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;

/** Все четыре события — SMS на телефон клиента через SmsGatewayClient. */
public final class SmsNotifier implements Notifier {

    private final SmsGatewayClient gateway;

    public SmsNotifier(SmsGatewayClient gateway) {
        this.gateway = gateway;
    }

    @Override
    public void orderPlaced(Order order) {
        send(order, order.customer().name() + ", заказ " + order.id()
                + " принят. Сумма: " + order.total());
    }

    @Override
    public void orderPaid(Order order) {
        send(order, "Заказ " + order.id() + " оплачен");
    }

    @Override
    public void orderShipped(Order order) {
        send(order, "Заказ " + order.id() + " передан в доставку, срок "
                + order.delivery().days() + " дн.");
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        send(order, "Заказ " + order.id() + " отменён");
    }

    private void send(Order order, String text) {
        String body = text.length() > SmsMessage.MAX_LENGTH
                ? text.substring(0, SmsMessage.MAX_LENGTH - 3) + "..."
                : text;
        SmsMessage message = new SmsMessage(msisdn(order.customer().phone()), body);
        try {
            gateway.submit(message);
        } catch (GatewayTimeoutException e) {
            throw new NotificationFailedException("SMS не доставлено: " + e.getMessage(), e);
        }
    }

    private static String msisdn(String phone) {
        return phone.startsWith("+") ? phone.substring(1) : phone;
    }
}
