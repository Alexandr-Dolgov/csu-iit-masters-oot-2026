package ru.csu.iit.master2026.oot.hw01bank;

import java.util.Objects;

public final class Transfer implements Command {

    private final Account from;
    private final Account to;
    private final Amount amount;

    public Transfer(Account from,
                    Account to,
                    Amount amount) {

        this.from = Objects.requireNonNull(from);
        this.to = Objects.requireNonNull(to);
        this.amount = Objects.requireNonNull(amount);

        if (from.equals(to)) {
            throw new IllegalArgumentException(
                    "Перевод на тот же счёт");
        }
    }

    @Override
    public void execute() {
        from.transferTo(to, amount);
    }

    @Override
    public void undo() {
        to.transferTo(from, amount);
    }
}
