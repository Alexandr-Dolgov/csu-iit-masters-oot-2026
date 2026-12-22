package ru.csu.iit.master2026.oot.hw02legacy;

import java.util.List;

/** Порт источника вещей, взятых напрокат. Шов для базы. */
public interface RentalSource {

    List<Rental> findActive();
}
