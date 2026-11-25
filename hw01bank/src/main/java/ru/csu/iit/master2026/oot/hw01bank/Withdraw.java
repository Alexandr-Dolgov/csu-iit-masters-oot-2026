package ru.csu.iit.master2026.oot.hw01bank;

/** Снятие со счёта. Отмена возвращает деньги на счёт. */
public final class Withdraw implements Command {

    private final Account account;
    private final Amount amount;

    public Withdraw(Account account, Amount amount) {
        this.account = account;
        this.amount = amount;
    }

    @Override
    public void execute() {
        account.withdraw(amount);
    }

    @Override
    public void undo() {
        // Отмена снятия — это возврат денег (пополнение)
        account.deposit(amount);
    }
}