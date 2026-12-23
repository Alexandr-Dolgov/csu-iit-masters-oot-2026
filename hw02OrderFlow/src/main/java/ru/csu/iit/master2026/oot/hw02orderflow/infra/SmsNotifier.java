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
        String text = order.customer().name() + ", заказ " + order.id() + " принят. Сумма: " + order.total();
        send(text, order);
    }

    @Override
    public void orderPaid(Order order) {
        send("Заказ " + order.id() + " оплачен", order);
    }

    @Override
    public void orderShipped(Order order) {
        send("Заказ " + order.id() + " передан в доставку, срок " + order.delivery().days() + " дн.", order);
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        send("Заказ " + order.id() + " отменён", order);
    }

    private void send(String text, Order order) {
        String body = truncate(text);
        String phone = formatPhone(order.customer().phone());

        try {
            gateway.submit(new SmsMessage(phone, body));
        } catch (GatewayTimeoutException e) {
            throw new NotificationFailedException("Не удалось отправить SMS", e);
        }
    }

    private String truncate(String text) {
        if (text.length() <= SmsMessage.MAX_LENGTH) {
            return text;
        }

        return text.substring(0, 157) + "...";
    }

    private String formatPhone(String phone) {
        if (!phone.contains("+")) {
            return phone;
        }

        return phone.substring(1);
    }
}
