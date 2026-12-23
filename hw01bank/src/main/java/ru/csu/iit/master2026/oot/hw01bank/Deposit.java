package ru.csu.iit.master2026.oot.hw01bank;

import java.util.Objects;

/** Пополнение счёта. Отмена снимает те же деньги — если они ещё на счёте. */
public final class Deposit implements Command {

    private final Account account;
    private final Amount amount;

    public Deposit(Account account, Amount amount) {
        this.account = Objects.requireNonNull(account);
        this.amount = Objects.requireNonNull(amount);
    }

    @Override
    public void execute() {
        account.deposit(amount);
    }

    @Override
    public void undo() {
        if (amount.kopecks() > 0 && account.balance() < amount.kopecks()) {
            throw new IllegalStateException("Недостаточно средств для отмены");
        }
        account.withdraw(amount);
    }
}
