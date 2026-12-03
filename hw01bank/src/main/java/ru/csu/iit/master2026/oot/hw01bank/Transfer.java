package ru.csu.iit.master2026.oot.hw01bank;

import java.util.Objects;

/**
 * Перевод между счетами.
 * Выполнение и отмена операции атомарны.
 */
public final class Transfer implements Command {

    private final Account from;
    private final Account to;
    private final Amount amount;

    public Transfer(Account from, Account to, Amount amount) {
        this.from = Objects.requireNonNull(from);
        this.to = Objects.requireNonNull(to);
        this.amount = Objects.requireNonNull(amount);

        if (from.equals(to)) {
            throw new IllegalArgumentException(
                    "Нельзя перевести деньги на тот же счёт");
        }
    }

    @Override
    public void execute() {
        move(from, to);
    }

    @Override
    public void undo() {
        move(to, from);
    }

    private void move(Account source, Account target) {
        source.withdraw(amount);

        try {
            target.deposit(amount);
        } catch (RuntimeException e) {
            source.deposit(amount);
            throw e;
        }
    }
}
