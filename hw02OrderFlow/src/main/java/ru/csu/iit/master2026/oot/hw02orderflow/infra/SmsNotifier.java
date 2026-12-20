package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;
import java.util.Objects;

/** Адаптер: Notifier -> SMS-шлюз. Правит номер, длину текста и проверяемое исключение. */
public final class SmsNotifier implements Notifier {

    private final SmsGatewayClient gateway;

    public SmsNotifier(SmsGatewayClient gateway) {
        this.gateway = Objects.requireNonNull(gateway);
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

    /// refund нужен бухгалтерии , в текст SMS по условию не входит
    @Override
    public void orderCancelled(Order order, Money refund) {
        send(order, "Заказ " + order.id() + " отменён");
    }

    /// Шлюзу нужен номер из 11 цифр без ведущего «+»
    /// 157 символов + "..." = ровно 160; текст ровно 160 не трогаем
    /// Проверяемое исключение вендора заворачиваем в доменное; остальные летят как есть
    private void send(Order order, String text) {
        String phone = order.customer().phone();
        String msisdn = phone.startsWith("+") ? phone.substring(1) : phone;
        String body = text.length() > SmsMessage.MAX_LENGTH
                ? text.substring(0, SmsMessage.MAX_LENGTH - 3) + "..."
                : text;
        try {
            gateway.submit(new SmsMessage(msisdn, body));
        } catch (GatewayTimeoutException e) {
            throw new NotificationFailedException("SMS не отправлено по заказу " + order.id(), e);
        }
    }
}