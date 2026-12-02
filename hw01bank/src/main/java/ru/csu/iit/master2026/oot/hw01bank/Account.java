package ru.csu.iit.master2026.oot.hw01bank;

import java.util.Objects;

/**
 * Счёт клиента — сущность: равенство по номеру, баланс меняется.
 *
 * <p>Два вида счетов:
 * <ul>
 *   <li>дебетовый — баланс никогда не меньше нуля;</li>
 *   <li>кредитный с лимитом — баланс никогда не меньше {@code -limit}.</li>
 * </ul>
 */
public final class Account {
    private final AccountId id;
    private final long limit;
    private long balance;

    private Account(AccountId id, long limit) {
        this.id = Objects.requireNonNull(id);
        this.limit = limit;
    }

    /** Дебетовый счёт с нулевым балансом. */
    public static Account debit(AccountId id) {
        return new Account(id, 0);
    }

    /** Кредитный счёт с нулевым балансом и лимитом {@code limit}. */
    public static Account credit(AccountId id, Amount limit) {
        return new Account(id, limit.kopecks());
    }

    public AccountId id() {
        return id;
    }

    /** Баланс в копейках; отрицательный — только у кредитного счёта. */
    public long balance() {
        return balance;
    }

    /** Сколько можно снять прямо сейчас, не нарушив инвариант счёта. */
    public Amount available() {
        if (balance > Long.MAX_VALUE - limit) {
            return new Amount(Long.MAX_VALUE);
        }
        return new Amount(balance + limit);
    }

    public void deposit(Amount amount) {
        balance = balanceAfterDeposit(amount);
    }

    /**
     * @throws IllegalStateException если {@code amount} больше {@link #available()};
     *                               баланс при этом не меняется
     */
    public void withdraw(Amount amount) {
        balance = balanceAfterWithdrawal(amount);
    }

    void transferTo(Account recipient, Amount amount) {
        long senderBalance = balanceAfterWithdrawal(amount);
        long recipientBalance = recipient.balanceAfterDeposit(amount);
        balance = senderBalance;
        recipient.balance = recipientBalance;
    }

    private long balanceAfterDeposit(Amount amount) {
        if (balance > Long.MAX_VALUE - amount.kopecks()) {
            throw new IllegalStateException("Баланс слишком велик");
        }
        return balance + amount.kopecks();
    }

    private long balanceAfterWithdrawal(Amount amount) {
        if (!available().isAtLeast(amount)) {
            throw new IllegalStateException("Недостаточно средств");
        }
        return balance - amount.kopecks();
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
