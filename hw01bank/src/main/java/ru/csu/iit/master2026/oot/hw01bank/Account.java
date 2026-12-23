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

    public static Account credit(AccountId id, Amount limit) {
        return new Account(id, limit);
    }

    public AccountId id() {
        return id;
    }

    public long balance() {
        return balance;
    }

    public Amount available() {
        return new Amount(Math.addExact(balance, limit.kopecks()));
    }

    public void deposit(Amount amount) {
        balance = balanceAfterDeposit(amount);
    }

    public void withdraw(Amount amount) {
        balance = balanceAfterWithdrawal(amount);
    }

    void transferTo(Account target, Amount amount) {
        Objects.requireNonNull(target);
        if (equals(target)) {
            throw new IllegalArgumentException("Нельзя перевести на тот же счёт");
        }
        long sourceBalance = balanceAfterWithdrawal(amount);
        long targetBalance = target.balanceAfterDeposit(amount);
        balance = sourceBalance;
        target.balance = targetBalance;
    }

    private long balanceAfterDeposit(Amount amount) {
        long result = Math.addExact(balance, amount.kopecks());
        Math.addExact(result, limit.kopecks());
        return result;
    }

    private long balanceAfterWithdrawal(Amount amount) {
        if (!available().isAtLeast(amount)) {
            throw new IllegalStateException("Недостаточно средств");
        }
        return Math.subtractExact(balance, amount.kopecks());
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Account account && id.equals(account.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
