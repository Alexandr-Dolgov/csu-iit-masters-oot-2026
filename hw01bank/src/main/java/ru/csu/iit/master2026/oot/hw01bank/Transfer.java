package ru.csu.iit.master2026.oot.hw01bank;

import java.util.Objects;
/**
 * Перевод между счетами. Атомарен: и выполнение, и отмена либо меняют оба счёта, либо ни одного.
 */
public final class Transfer implements Command {

    private final Account from;
    private final Account to;
    private final Amount amount;
    private boolean executed;

    private void checkCanDeposit(Account account, Amount value){
        try {
            Math.addExact(account.balance(), value.kopecks());
        } catch (ArithmeticException e){
            throw new IllegalArgumentException("переполнение счёта" + account.id(), e);
        }
    }

    /** @throws IllegalArgumentException если {@code from} и {@code to} — один и тот же счёт */
    public Transfer(Account from, Account to, Amount amount) {
        this.from = Objects.requireNonNull(from);
        this.to = Objects.requireNonNull(to);
        this.amount = Objects.requireNonNull(amount);

        if (from.equals(to)){
            throw new IllegalArgumentException("нельзя переводить на тот же счёт");
        }
        this.executed = false;
    }

    @Override
    public void execute() {
        if (executed){
            throw new IllegalArgumentException("перевод выполнен");
        }

        if (!from.available().isAtLeast(amount)){
            throw new IllegalArgumentException("недостаточно средств");
        }

        checkCanDeposit(to, amount);
        from.withdraw(amount);
        to.deposit(amount);
        executed = true;
    }

    @Override
    public void undo() {
        if (!executed){
            throw new IllegalArgumentException("перевод выполнен");
        }

        if (!from.available().isAtLeast(amount)){
            throw new IllegalArgumentException("недостаточно средств");
        }
        checkCanDeposit(from, amount);
        to.withdraw(amount);
        from.deposit(amount);
        executed = false;
    }

}
