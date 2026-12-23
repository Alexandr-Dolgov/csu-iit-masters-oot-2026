package ru.csu.iit.master2026.oot.hw02legacy;

import java.util.List;

/** Источник вещей, взятых напрокат. Шов для базы. */
public interface RentalSource {

    /** Вещи, которые ещё не вернули. */
    List<Rental> findActive();
}
