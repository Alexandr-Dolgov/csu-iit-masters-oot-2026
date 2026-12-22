package ru.csu.iit.master2026.oot.hw02legacy;

import java.util.List;

/** Заглушка: на вопрос возвращает заготовленный список и не запоминает вызовы. */
final class StubRentalSource implements RentalSource {

    private final List<Rental> rentals;

    StubRentalSource(Rental... rentals) {
        this.rentals = List.of(rentals);
    }

    @Override
    public List<Rental> findActive() {
        return rentals;
    }
}
