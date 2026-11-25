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
        if (from.equals(to)) {
            throw new IllegalArgumentException("Нельзя перевести на тот же счёт");
        }
        this.from = from;
        this.to = to;
        this.amount = amount;
    }

    @Override
    public void execute() {
        // 1. Сначала снимаем. Если не хватает - упадет IllegalStateException,
        // и to не будет изменен (атомарность).
        from.withdraw(amount);

        // 2. Пополняем.
        to.deposit(amount);
    }

    @Override
    public void undo() {
        // Отмена перевода - это обратный перевод.
        // Сначала снимаем с to.
        to.withdraw(amount);
        // Потом возвращаем на from.
        from.deposit(amount);
    }
}