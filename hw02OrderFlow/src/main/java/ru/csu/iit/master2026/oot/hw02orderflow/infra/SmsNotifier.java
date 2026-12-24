package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;

import java.util.Objects;

/**
 * Паттерн «Адаптер»: переводит контракт {@link Notifier} в вызовы стороннего {@link SmsGatewayClient}.
 */
public final class SmsNotifier implements Notifier {

    private static final String ELLIPSIS = "...";

    private final SmsGatewayClient gateway;

    public SmsNotifier(SmsGatewayClient gateway) {
        this.gateway = Objects.requireNonNull(gateway, "gateway must not be null");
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
        String phone = order.customer().phone();
        String msisdn = phone.startsWith("+") ? phone.substring(1) : phone;
        String body = truncate(text);
        try {
            gateway.submit(new SmsMessage(msisdn, body));
        } catch (GatewayTimeoutException e) {
            throw new NotificationFailedException("Не удалось отправить SMS для заказа " + order.id(), e);
        }
    }

    private static String truncate(String text) {
        if (text.length() <= SmsMessage.MAX_LENGTH) {
            return text;
        }
        return text.substring(0, SmsMessage.MAX_LENGTH - ELLIPSIS.length()) + ELLIPSIS;
    }
}
