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
    private final MessageTemplates templates = new RuTemplates();
    private final Phrases phrases = templates.phrases();

    public SmsNotifier(SmsGatewayClient gateway) {
        this.gateway = gateway;
    }

    @Override
    public void orderPlaced(Order order) {
        send(order, phrases.placed(order.customer().name(), order.id(), templates.moneyFormat().format(order.total())));
    }

    @Override
    public void orderPaid(Order order) {
        send(order, phrases.paid(order.id()));
    }

    @Override
    public void orderShipped(Order order) {
        send(order, phrases.shipped(order.id(), order.delivery().days()));
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        send(order, phrases.cancelled(order.id()));
    }

    private void send(Order order, String text) {
        String phone = order.customer().phone().replaceFirst("^\\+", "");
        if (text.length() > SmsMessage.MAX_LENGTH) {
            text = text.substring(0, SmsMessage.MAX_LENGTH - 3) + "...";
        }
        try {
            gateway.submit(new SmsMessage(phone, text));
        } catch (GatewayTimeoutException e) {
            throw new NotificationFailedException(e.getMessage(), e);
        }
    }
}
