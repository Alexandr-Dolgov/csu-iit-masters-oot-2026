package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

/** Звено отправляет уведомление или передаёт выбор канала дальше. */
public interface ChannelRule {

    boolean deliver(Order order, String text);
}
