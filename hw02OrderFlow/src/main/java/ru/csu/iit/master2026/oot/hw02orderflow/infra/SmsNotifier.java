package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.app.*;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;

/**
 * Событие	Текст
 * orderPlaced	Анна, заказ ORD-1 принят. Сумма: 3490.00 руб.
 * orderPaid	Заказ ORD-1 оплачен
 * orderShipped	Заказ ORD-1 передан в доставку, срок 1 дн.
 * orderCancelled	Заказ ORD-1 отменён
 */
public class SmsNotifier implements Notifier {
    private final SmsGatewayClient smsGatewayClient;

    public SmsNotifier(SmsGatewayClient smsGatewayClient){
         this.smsGatewayClient = smsGatewayClient;
    }

    @Override
    public void orderPlaced(Order order) {
        String text = order.customer().name() + ", заказ " + order.id() + " принят. Сумма: " +order.total();
        sendSms(order.customer().phone(), text);
    }

    @Override
    public void orderPaid(Order order) {
        String text = "Заказ " + order.id() + " оплачен";
        sendSms(order.customer().phone(), text);
    }

    @Override
    public void orderShipped(Order order) {
        String text = "Заказ " + order.id() + " передан в доставку, срок " + order.delivery().days() + " дн.";
        sendSms(order.customer().phone(), text);
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        String text = "Заказ " + order.id() + " отменён";
        sendSms(order.customer().phone(), text);
    }

    private String smsTrim(String text){
        if (text.length() <= SmsMessage.MAX_LENGTH) {
            return text;
        }
        return text.substring(0, 157) + "...";
    }

    private void sendSms (String phone, String text){
        SmsMessage smsMessage = new SmsMessage(phone.replaceAll("[^0-9]", ""), smsTrim(text));
        try {
            smsGatewayClient.submit(smsMessage);
        } catch (GatewayTimeoutException e) {
            throw new NotificationFailedException("Не удалось отправить SMS", e);
        }
    }
}