package ru.csu.iit.master2026.oot.hw01bank;

import java.util.Objects;

public final class Account {

    private final AccountId id;
    private final Amount limit;

    private long balance;

    private Account(AccountId id, Amount limit) {
        this.id = Objects.requireNonNull(id);
        this.limit = Objects.requireNonNull(limit);
    }

    public static Account debit(AccountId id) {
        return new Account(id, Amount.ZERO);
    }

    public static Account credit(
            AccountId id, Amount limit) {

        return new Account(id, limit);
    }

    public AccountId id() {
        return id;
    }

    public long balance() {
        return balance;
    }

    public Amount available() {
        if (balance > Long.MAX_VALUE - limit.kopecks()) {
            return new Amount(Long.MAX_VALUE);
        }

        return new Amount(balance + limit.kopecks());
    }

    public void deposit(Amount amount) {
        balance = balanceAfterDeposit(amount);
    }

    public void withdraw(Amount amount) {
        balance = balanceAfterWithdraw(amount);
    }

    private long balanceAfterDeposit(Amount amount) {
        try {
            return Math.addExact(balance, amount.kopecks());
        } catch (ArithmeticException e) {
            throw new IllegalStateException(
                    "Переполнение баланса", e);
        }
    }

    private long balanceAfterWithdraw(Amount amount) {
        if (!available().isAtLeast(amount)) {
            throw new IllegalStateException(
                    "Недостаточно доступных средств");
        }

        return balance - amount.kopecks();
    }

    void transferTo(Account to, Amount amount) {
        if (equals(to)) {
            throw new IllegalArgumentException(
                    "Перевод на тот же счёт");
        }

        long newFromBalance =
                balanceAfterWithdraw(amount);

        long newToBalance =
                to.balanceAfterDeposit(amount);

        balance = newFromBalance;
        to.balance = newToBalance;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Account other
                && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
