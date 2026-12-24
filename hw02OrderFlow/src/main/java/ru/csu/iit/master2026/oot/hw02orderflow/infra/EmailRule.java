package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

public class EmailRule implements ChannelRule{

    @Override
    public boolean deliver(Order order, String text) {
        System.out.println("[ " + order.customer().email() + "] " + text);
        return true;
    }
}
