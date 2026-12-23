package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;

/** Двойники для тестов сценариев: заказы в памяти, уведомления запоминаются. Поля открыты для проверок. */
final class TestInfrastructure {

    final InMemoryOrderRepository orders = new InMemoryOrderRepository();
    final RecordingNotifier notifier = new RecordingNotifier();

    public OrderRepository orders() {
        return orders;
    }

    public Notifier notifier() {
        return notifier;
    }

    /** События без контейнера: доставляет лямбда, подписчик один — уведомления. */
    public OrderEvents events() {
        return event -> {
            if (event instanceof OrderPaid paid) {
                notifier.orderPaid(paid.order());
            }
        };
    }
}
