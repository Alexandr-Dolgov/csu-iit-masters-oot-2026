package ru.csu.iit.master2026.oot.hw01bank;

import java.util.Objects;

/**
 * Счёт клиента — сущность: равенство по номеру,
 * баланс меняется.
 */
public final class Account {

    private final AccountId id;
    private final Amount limit;
    private long balance;

    private Account(AccountId id, Amount limit) {
        this.id = Objects.requireNonNull(id);
        this.limit = Objects.requireNonNull(limit);
        this.balance = 0;
    }

    /** Дебетовый счёт с нулевым балансом. */
    public static Account debit(AccountId id) {
        return new Account(id, Amount.ZERO);
    }

    /** Кредитный счёт с нулевым балансом и лимитом. */
    public static Account credit(AccountId id, Amount limit) {
        return new Account(id, limit);
    }

    public AccountId id() {
        return id;
    }

    /** Баланс в копейках. */
    public long balance() {
        return balance;
    }

    /** Сколько можно снять прямо сейчас. */
    public Amount available() {
        return new Amount(Math.addExact(balance, limit.kopecks()));
    }

    public void deposit(Amount amount) {
        long newBalance = Math.addExact(balance, amount.kopecks());
        Math.addExact(newBalance, limit.kopecks());
        balance = newBalance;
    }

    /**
     * Если сумма превышает доступные средства,
     * баланс не меняется.
     */
    public void withdraw(Amount amount) {
        if (!available().isAtLeast(amount)) {
            throw new IllegalStateException("Недостаточно средств");
        }

        balance = Math.subtractExact(balance, amount.kopecks());
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Account other && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
