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
    /** Нижняя граница баланса: 0 у дебетового счёта, {@code -limit} у кредитного. */
    private final long floor;
    private long balance;

    private Account(AccountId id, long floor) {
        this.id = Objects.requireNonNull(id);
        this.floor = floor;
        this.balance = 0;
    }

    /** Дебетовый счёт с нулевым балансом. */
    public static Account debit(AccountId id) {
        return new Account(id, 0);
    }

    /** Кредитный счёт с нулевым балансом и лимитом {@code limit}. */
    public static Account credit(AccountId id, Amount limit) {
        Objects.requireNonNull(limit);
        return new Account(id, Math.negateExact(limit.kopecks()));
    }

    public AccountId id() {
        return id;
    }

    /** Баланс в копейках; отрицательный — только у кредитного счёта. */
    public long balance() {
        return balance;
    }

    /**
     * Сколько можно снять прямо сейчас, не нарушив инвариант счёта.
     *
     * @throws ArithmeticException если разность баланса и нижней границы не помещается в {@code long}
     */
    public Amount available() {
        return new Amount(Math.subtractExact(balance, floor));
    }

    public void deposit(Amount amount) {
        change(Objects.requireNonNull(amount).kopecks());
    }

    /**
     * @throws IllegalStateException если {@code amount} больше {@link #available()};
     *                               баланс при этом не меняется
     */
    public void withdraw(Amount amount) {
        change(Math.negateExact(Objects.requireNonNull(amount).kopecks()));
    }

    /**
     * Перевод {@code amount} с {@code source} на {@code target}.
     * Оба следующих баланса считаются до записи, поэтому ошибка любого шага
     * (нехватка средств, переполнение, нарушение границы) оставляет оба счёта как были.
     */
    static void transfer(Account source, Account target, Amount amount) {
        Objects.requireNonNull(source);
        Objects.requireNonNull(target);
        Objects.requireNonNull(amount);
        if (source.equals(target)) {
            throw new IllegalArgumentException("Перевод на тот же счёт");
        }
        long kopecks = amount.kopecks();
        long nextSource = source.balanceAfter(Math.negateExact(kopecks));
        long nextTarget = target.balanceAfter(kopecks);
        source.balance = nextSource;
        target.balance = nextTarget;
    }

    private void change(long delta) {
        balance = balanceAfter(delta);
    }

    /** Следующий баланс. Поле {@link #balance} не меняется. */
    private long balanceAfter(long delta) {
        long next;
        try {
            next = Math.addExact(balance, delta);
        } catch (ArithmeticException ex) {
            throw new IllegalStateException("Баланс не помещается в long", ex);
        }
        if (next < floor) {
            throw new IllegalStateException("Недостаточно средств");
        }
        return next;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Account other && id.equals(other.id);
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
