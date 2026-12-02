package ru.csu.iit.master2026.oot.hw01bank;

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
        account.withdraw(amount);
    }
}