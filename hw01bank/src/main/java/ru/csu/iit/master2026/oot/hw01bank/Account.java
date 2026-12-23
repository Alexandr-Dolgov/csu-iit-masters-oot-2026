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
    private long balance;
    private final Amount limits;
    private final AccountId id;

    private Account(AccountId id) {
        this.id = id;
        this.balance = 0;
        limits = null;
    }

    private Account(AccountId id, Amount limits) {
        this.id = id;
        this.balance = 0;
        this.limits = limits;
    }

    /** Дебетовый счёт с нулевым балансом. */
    public static Account debit(AccountId id) {
        return new Account(id);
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
        if (limits != null) {
            return new Amount(Math.addExact(balance, limits.kopecks()));
        }
        return new Amount(balance);
    }

    public void deposit(Amount amount) {
        this.balance = Math.addExact(balance, amount.kopecks());
    }

    /**
     * @throws IllegalStateException если {@code amount} больше {@link #available()};
     *                               баланс при этом не меняется
     */
    public void withdraw(Amount amount) {
        if (amount.kopecks() > this.available().kopecks()){
            throw new IllegalStateException("Недопустимая сумма снятия. На балансе: " +
                    balance() + " коп. Сумма снятия: " + amount.kopecks());
        }
        this.balance = Math.subtractExact(balance(), amount.kopecks());
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Account account = (Account) o;
        return Objects.equals(id, account.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
