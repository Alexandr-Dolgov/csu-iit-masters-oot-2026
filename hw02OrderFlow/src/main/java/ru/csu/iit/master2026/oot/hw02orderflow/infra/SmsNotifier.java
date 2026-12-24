package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;

/** Адаптер SMS-шлюза: все события уходят SMS на телефон клиента. */
public final class SmsNotifier implements Notifier {

    private final SmsGatewayClient gateway;

    public SmsNotifier(SmsGatewayClient gateway) {
        this.gateway = gateway;
    }

    @Override
    public void orderPlaced(Order order) {
        String text = order.customer().name() + ", заказ " + order.id()
                + " принят. Сумма: " + order.total();
        send(order, text);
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
        String phone = order.customer().phone();
        // Убираем "+" из номера: +79000000001 → 79000000001
        String msisdn = phone.startsWith("+") ? phone.substring(1) : phone;
        String body = truncate(text);
        try {
            gateway.submit(new SmsMessage(msisdn, body));
        } catch (GatewayTimeoutException e) {
            throw new NotificationFailedException("SMS не доставлено: " + e.getMessage(), e);
        }
    }

    /** Обрезает текст до 160 символов: если длиннее — 157 символов + "..." */
    private static String truncate(String text) {
        if (text.length() <= SmsMessage.MAX_LENGTH) {
            return text;
        }
        return text.substring(0, SmsMessage.MAX_LENGTH - 3) + "...";
    }
}