package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;

// адаптер
public class SmsNotifier implements Notifier {

    private final SmsGatewayClient gateway;

    public SmsNotifier(SmsGatewayClient gateway) {
        this.gateway = gateway;
    }

    @Override
    public void orderPlaced(Order order) {
        String text = order.customer().name() + ", заказ " + order.id() + " принят. Сумма: " + order.total() + " руб.";

        send(order, text);
    }

    @Override
    public void orderPaid(Order order) {
        String text = "Заказ " + order.id() + "оплачен";

        send(order, text);
    }

    @Override
    public void orderShipped(Order order) {
        String text = "Заказ " + order.id() + "передан в доставку, срок " + order.delivery().days() + " дн.";

        send(order, text);
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        String text = "Заказ " + order.id() + "отменён";

        send(order, text);
    }

    private void send(Order order, String text) {

        // Убирает + из номера
        String phone = order.customer().phone().replaceFirst("^\\+", "");

        // Сокращает текст до 160 символов
        if (text.length() > 160) {
            text = text.substring(0, 157) + "...";
        }

        // Исключение на случай ошибки
        try {
            gateway.submit(new SmsMessage(phone, text));
        }
        catch (GatewayTimeoutException e) {
            throw new NotificationFailedException("Не удалось отправить SMS", e);
        }
    }
}
