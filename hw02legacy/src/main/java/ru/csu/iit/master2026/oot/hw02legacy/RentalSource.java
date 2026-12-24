package ru.csu.iit.master2026.oot.hw02legacy;

import java.util.List;

/** Порт: источник данных о прокате. */
public interface RentalSource {
    List<Rental> findActive();
}