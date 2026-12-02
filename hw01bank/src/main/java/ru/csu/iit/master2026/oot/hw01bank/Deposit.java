package ru.csu.iit.master2026.oot.hw01bank;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/** Пополнение счёта. Отмена снимает те же деньги — если они ещё на счёте. */
public final class Deposit implements Command {
    private final Account account;
    private final Amount amount;
    private final Deque<Long> minimumBalances = new ArrayDeque<>();

    public Deposit(Account account, Amount amount) {
        this.account = Objects.requireNonNull(account);
        this.amount = Objects.requireNonNull(amount);
    }

    @Override
    public void execute() {
        account.deposit(amount);
        minimumBalances.push(Math.min(amount.kopecks(), account.balance()));
    }

    @Override
    public void undo() {
        Long minimumBalance = minimumBalances.peek();
        if (minimumBalance == null) {
            throw new IllegalStateException("Нет выполненного пополнения");
        }
        if (amount.kopecks() > 0 && account.balance() < minimumBalance) {
            throw new IllegalStateException("Недостаточно средств для отмены пополнения");
        }
        account.withdraw(amount);
        minimumBalances.pop();
    }
}
