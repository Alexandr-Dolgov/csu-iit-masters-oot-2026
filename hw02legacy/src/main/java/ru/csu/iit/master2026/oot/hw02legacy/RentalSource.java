package ru.csu.iit.master2026.oot.hw02legacy;

import java.util.List;

/**
 * Шов для источника вещей, взятых напрокат.
 *
 * <p>В продакшене — {@link RentalDatabase}, в тестах — заглушка с заготовленным списком.
 */
public interface RentalSource {

    /** Вещи, которые ещё не вернули. */
    List<Rental> findActive();
}
