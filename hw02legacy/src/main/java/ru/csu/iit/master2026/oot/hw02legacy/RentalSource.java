package ru.csu.iit.master2026.oot.hw02legacy;

import java.util.List;

/** Шов для базы: откуда брать невозвращённые вещи. */
public interface RentalSource {

    List<Rental> findActive();
}