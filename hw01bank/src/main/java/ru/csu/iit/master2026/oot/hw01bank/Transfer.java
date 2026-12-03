package ru.csu.iit.master2026.oot.hw01bank;

/**
 * Перевод между счетами. Атомарен: и выполнение, и отмена либо меняют оба счёта, либо ни одного.
 */
public final class Transfer implements Command {
    private final Account from;
    private final Account to;
    private final Amount amount;

    /** @throws IllegalArgumentException если {@code from} и {@code to} — один и тот же счёт */
    public Transfer(Account from, Account to, Amount amount) {
        this.from = from;
        this.to = to;
        if (from.equals(to)){
            throw new IllegalArgumentException("Нельзя перевести самому себе");
        }
        this.amount = amount;
    }

    @Override
    public void execute() {
        Math.addExact(to.balance(), amount.kopecks());
        from.withdraw(amount);
        to.deposit(amount);
    }

    @Override
    public void undo() {
        Math.addExact(from.balance(), amount.kopecks());
        to.withdraw(amount);
        from.deposit(amount);
    }
}
