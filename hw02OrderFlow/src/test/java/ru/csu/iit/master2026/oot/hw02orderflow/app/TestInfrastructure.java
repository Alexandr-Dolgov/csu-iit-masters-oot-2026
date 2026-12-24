package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;

/** Тестовое семейство: заказы в памяти, шпион-нотификатор. Без интерфейса Infrastructure. */
final class TestInfrastructure {

    final InMemoryOrderRepository orders = new InMemoryOrderRepository();
    final RecordingNotifier notifier = new RecordingNotifier();

    OrderRepository orders() { return orders; }
    Notifier notifier() { return notifier; }
}