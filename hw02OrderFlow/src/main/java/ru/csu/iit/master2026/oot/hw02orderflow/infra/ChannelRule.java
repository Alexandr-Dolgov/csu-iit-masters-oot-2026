package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;

import java.util.List;
import java.util.Set;

/**
 * Б4. Цепочка выбора канала.
 */
public interface ChannelRule {
    boolean deliver(Order order, String text);
}
