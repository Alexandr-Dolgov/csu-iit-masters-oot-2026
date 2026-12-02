package ru.csu.iit.master2026.oot.hw01bank;

public final class Transfer implements Command {
    private final Account from;
    private final Account to;
    private final Amount amount;

    public Transfer(Account from, Account to, Amount amount) {
        if (from.id().equals(to.id())) {
            throw new IllegalArgumentException("Нельзя перевести на тот же счёт");
        }
        this.from = from;
        this.to = to;
        this.amount = amount;
    }

    @Override
    public void execute() {
        // Сначала проверяем инвариант, потом меняем состояние (атомарность)
        if (!from.available().isAtLeast(amount)) {
            throw new IllegalStateException("Недостаточно средств для перевода");
        }
        from.withdraw(amount);
        to.deposit(amount);
    }

    @Override
    public void undo() {
        // При отмене также гарантируем атомарность: сначала проверяем, что целевой счёт может вернуть деньги
        if (!to.available().isAtLeast(amount)) {
            throw new IllegalStateException("Невозможно отменить перевод: недостаточно средств на целевом счёте");
        }
        to.withdraw(amount);
        from.deposit(amount);
    }
}