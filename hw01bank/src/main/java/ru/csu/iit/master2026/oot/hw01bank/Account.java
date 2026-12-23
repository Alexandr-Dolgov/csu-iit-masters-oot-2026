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
 *
 * <p>Как устроить два вида внутри — решать вам; снаружи доступны только фабрики ниже.
 * Добавлять поля, классы и интерфейсы можно, менять публичные сигнатуры — нельзя.
 */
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
        if (balance > Long.MAX_VALUE - limit.kopecks()) {
            return new Amount(Long.MAX_VALUE);
        }

        return new Amount(balance + limit.kopecks());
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
        if (equals(recipient)) {
            throw new IllegalArgumentException("Перевод на тот же счёт запрещён");
        }

        long senderBalance = balanceAfterWithdrawal(amount);
        long recipientBalance = recipient.balanceAfterDeposit(amount);

        balance = senderBalance;
        recipient.balance = recipientBalance;
    }

    private long balanceAfterDeposit(Amount amount) {
        try {
            return Math.addExact(balance, amount.kopecks());
        } catch (ArithmeticException e) {
            throw new IllegalStateException("Переполнение баланса");
        }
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
