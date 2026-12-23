package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;

public class SmsNotifier implements Notifier {

    private final SmsGatewayClient gateway;

    public SmsNotifier(SmsGatewayClient gateway) {
        this.gateway = gateway;
    }

    private void submitNotification(Customer customer, String text) {
        try {
            String phone = customer.phone();

            String msisdn = phone.startsWith("+") ? phone.replace("+", "") : phone;
            String body = text.length() > 160 ? text.substring(0, 157) + "..." : text;

            gateway.submit(new SmsMessage(msisdn, body));
        } catch (GatewayTimeoutException ex) {
            throw new NotificationFailedException(ex.getMessage(), ex);
        }
    }

    @Override
    public void orderPlaced(Order order) {
        String text = order.customer().name() + ", заказ " + order.id() + " принят. Сумма: " + order.total();
        submitNotification(order.customer(), text);
    }

    @Override
    public void orderPaid(Order order) {
        String text = "Заказ " + order.id() + " оплачен";
        submitNotification(order.customer(), text);
    }

    @Override
    public void orderShipped(Order order) {
        String text = "Заказ " + order.id() + " передан в доставку, срок " + order.delivery().days() + " дн.";
        submitNotification(order.customer(), text);
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        String text = "Заказ " + order.id() + " отменён";
        submitNotification(order.customer(), text);
    }
}
