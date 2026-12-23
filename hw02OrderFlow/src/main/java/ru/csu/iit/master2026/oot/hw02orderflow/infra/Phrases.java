package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

public interface Phrases {
    String placed(String name, OrderId id, String total);

    String express();

    String paid(OrderId id);

    String shipped(OrderId id, int days);

    String cancelled(OrderId id);
}
