package ru.csu.iit.master2026.oot.hw01bank;

import java.util.Objects;

public final class Withdraw implements Command {

    private final Account account;
    private final Amount amount;

    public Withdraw(Account account, Amount amount) {
        this.account = Objects.requireNonNull(account);
        this.amount = Objects.requireNonNull(amount);
    }

    @Override
    public void execute() {
        account.withdraw(amount);
    }

    @Override
    public void undo() {
        account.deposit(amount);
    }
}