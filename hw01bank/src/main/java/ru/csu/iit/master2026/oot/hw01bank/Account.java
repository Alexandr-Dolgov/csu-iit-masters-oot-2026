package ru.csu.iit.master2026.oot.hw01bank;

import java.util.Objects;

public final class Account {

    private final AccountId id;
    private final Amount limit; // 0 для дебетового, положительный для кредитного
    private long balance;       // может быть отрицательным

    // Делаем конструктор приватным, чтобы снаружи могли создавать только через фабрики
    private Account(AccountId id, Amount limit) {
        this.id = Objects.requireNonNull(id);
        this.limit = Objects.requireNonNull(limit);
        this.balance = 0;
    }

    /** Дебетовый счёт с нулевым балансом. */
    public static Account debit(AccountId id) {
        return new Account(id, Amount.ZERO);
    }

    /** Кредитный счёт с нулевым балансом и лимитом {@code limit}. */
    public static Account credit(AccountId id, Amount limit) {
        return new Account(id, limit);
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
        // Доступно = текущий баланс + лимит.
        // Если баланс -500, а лимит 1000, доступно 500.
        // Если баланс 100, а лимит 0, доступно 100.
        long availableKopecks = balance + limit.kopecks();
        // Если вдруг получилось отрицательное (хотя по логике не должно), возвращаем 0
        return new Amount(Math.max(0, availableKopecks));
    }

    public void deposit(Amount amount) {
        // Пополнить можно на любую сумму (она уже проверена в Amount)
        this.balance += amount.kopecks();
    }

    /**
     * @throws IllegalStateException если {@code amount} больше {@link #available()};
     *                               баланс при этом не меняется
     */
    public void withdraw(Amount amount) {
        if (amount.kopecks() > available().kopecks()) {
            throw new IllegalStateException("Недостаточно средств для снятия " + amount);
        }
        // Вычитаем
        this.balance -= amount.kopecks();
    }

    // Сущность: равенство по номеру (AccountId)
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Account account = (Account) o;
        return id.equals(account.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Account[" + id + ", balance=" + balance + "]";
    }
}