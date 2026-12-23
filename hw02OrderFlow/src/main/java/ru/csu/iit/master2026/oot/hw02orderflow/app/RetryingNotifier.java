package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

public class RetryingNotifier implements Notifier{
    private final int maxAttempts;
    private final Notifier inner;

    public RetryingNotifier(Notifier inner,  int maxAttempts){
        if (maxAttempts < 1){
            throw  new IllegalArgumentException();
        }
        this.inner = inner;
        this.maxAttempts = maxAttempts;
    }

    @Override
    public void orderPlaced(Order order) {
        retry(() -> inner.orderPlaced(order));
    }

    @Override
    public void orderPaid(Order order) {
        retry(() -> inner.orderPaid(order));
    }

    @Override
    public void orderShipped(Order order) {
        retry(() -> inner.orderShipped(order));
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        retry(() -> inner.orderCancelled(order, refund));
    }

    private void retry(Runnable action) {
        for (int i = 1; i <= maxAttempts; i++){
            try{
                action.run();
                return;
            } catch (NotificationFailedException e) {
                if (i == maxAttempts) {
                    throw e;
                }
            }
        }
    }
}
