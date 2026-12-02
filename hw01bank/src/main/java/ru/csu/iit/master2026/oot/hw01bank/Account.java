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
    private final long limit;
    private long balance;

    private Account(AccountId id, Amount limit){
        this.id = Objects.requireNonNull(id);
        this.limit = Objects.requireNonNull(limit).kopecks();
        this.balance = 0;
    }

    /** Дебетовый счёт с нулевым балансом. */
    public static Account debit(AccountId id) {
        return  new Account(id, Amount.ZERO);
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
        return new Amount(Math.addExact(balance, limit));
    }

    public void deposit(Amount amount) {
        Objects.requireNonNull(amount);
        balance = Math.addExact(balance, amount.kopecks());
    }

    /**
     * @throws IllegalStateException если {@code amount} больше {@link #available()};
     *                               баланс при этом не меняется
     */
    public void withdraw(Amount amount) {
        Objects.requireNonNull(amount);
         if (!available().isAtLeast(amount)){
             throw new IllegalArgumentException("недостаточно средств");
         }
         balance = Math.subtractExact(balance, amount.kopecks());
    }

    @Override
    public  boolean equals(Object obj){
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Account other)) {
            return false;
        }
        return id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
