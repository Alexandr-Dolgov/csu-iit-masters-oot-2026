package ru.csu.iit.master2026.oot.hw01bank;

/** Пополнение счёта. Отмена снимает те же деньги — если они ещё на счёте. */
public final class Deposit implements Command {

    private final Account account;
    private final Amount amount;

    public Deposit(Account account, Amount amount) {
        this.account = account;
        this.amount = amount;
    }

    @Override
    public void execute() {
        account.deposit(amount);
    }

    @Override
    public void undo() {
        // Отмена пополнения — это снятие.
        // Если денег уже нет, account.withdraw кинет IllegalStateException (как и требуется)
        account.withdraw(amount);
    }
}