package ru.csu.iit.master2026.oot.hw02legacy;

import java.util.List;

/** Откуда брать вещи, которые ещё не вернули. */
public interface RentalSource {

    List<Rental> findActive();
}
