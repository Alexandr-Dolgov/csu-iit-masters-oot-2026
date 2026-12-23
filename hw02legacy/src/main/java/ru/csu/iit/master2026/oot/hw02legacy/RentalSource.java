package ru.csu.iit.master2026.oot.hw02legacy;

import java.util.List;

/** Откуда берутся невозвращённые вещи. Шов: в тесте вместо базы — готовый список. */
public interface RentalSource {

    List<Rental> findActive();
}
