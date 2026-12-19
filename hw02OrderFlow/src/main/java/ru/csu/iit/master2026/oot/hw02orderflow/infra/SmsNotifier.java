package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;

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

    private String normalizePhone(String phone) {
        return phone.startsWith("+") ? phone.substring(1) : phone;
    }

    private String truncate(String text) {
        if (text.length() <= SmsMessage.MAX_LENGTH) {
            return text;
        }
        return text.substring(0, SmsMessage.MAX_LENGTH - 3) + "...";
    }

    private void send(Order order, String text) {
        String phone = normalizePhone(order.customer().phone());
        SmsMessage message = new SmsMessage(phone, truncate(text));

        try {
            gateway.submit(message);
        } catch (GatewayTimeoutException e) {
            throw new NotificationFailedException(
                    "Не удалось отправить SMS", e
            );
        }
    }
}