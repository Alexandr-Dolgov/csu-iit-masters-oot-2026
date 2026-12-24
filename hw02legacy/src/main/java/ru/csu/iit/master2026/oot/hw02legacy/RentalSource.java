package ru.csu.iit.master2026.oot.hw02legacy;

import java.util.List;

/** Источник активных аренд. */
public interface RentalSource {
    List<Rental> findActive();
}
