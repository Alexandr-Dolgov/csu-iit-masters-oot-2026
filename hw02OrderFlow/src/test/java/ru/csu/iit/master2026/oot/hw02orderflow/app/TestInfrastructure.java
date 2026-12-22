package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;

/** Семейство для тестов: заказы в памяти, уведомления запоминаются. Поля открыты для проверок. */
final class TestInfrastructure  {

    final InMemoryOrderRepository orders = new InMemoryOrderRepository();
    final RecordingNotifier notifier = new RecordingNotifier();


    public OrderRepository orders() {
        return orders;
    }


    public Notifier notifier() {
        return notifier;
    }
    /** Доставка событий без контейнера: OrderPaid уходит в тот же RecordingNotifier. */
    OrderEvents events() {
        return event -> {
            if (event instanceof OrderPaid paid) {
                notifier.orderPaid(paid.order());
            }
        };
    }
}
