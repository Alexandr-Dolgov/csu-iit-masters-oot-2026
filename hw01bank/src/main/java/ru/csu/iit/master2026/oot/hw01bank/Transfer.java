package ru.csu.iit.master2026.oot.hw01bank;

import java.util.Objects;

public final class Transfer implements Command {

    private final Account from;
    private final Account to;
    private final Amount amount;
    private boolean executed;

    public Transfer(Account from, Account to, Amount amount) {
        this.from = Objects.requireNonNull(from);
        this.to = Objects.requireNonNull(to);
        this.amount = Objects.requireNonNull(amount);
        if (from.equals(to)) {
            throw new IllegalArgumentException("Нельзя перевести на тот же счёт");
        }
    }

    @Override
    public void execute() {
        if (executed) {
            throw new IllegalStateException("Команда уже выполнена");
        }
        from.transferTo(to, amount);
        executed = true;
    }

    @Override
    public void undo() {
        if (!executed) {
            throw new IllegalStateException("Команда не выполнена");
        }
        to.transferTo(from, amount);
        executed = false;
    }
}
