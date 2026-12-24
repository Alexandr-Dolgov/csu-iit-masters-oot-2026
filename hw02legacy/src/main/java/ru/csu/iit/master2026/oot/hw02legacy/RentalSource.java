package ru.csu.iit.master2026.oot.hw02legacy;

import java.util.List;

/** Шов для получения активных аренд вместо прямого обращения к одиночке {@link RentalDatabase}. */
@FunctionalInterface
public interface RentalSource {

    List<Rental> findActive();
}
