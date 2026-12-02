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
    private long balance;
    private final long limit;

    private Account(AccountId id, long limit) {
        this.id = Objects.requireNonNull(id);
        this.limit = limit;
        this.balance = 0;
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
        return new Amount(balance + limit);
    }

    public void deposit(Amount amount) {
        this.balance += amount.kopecks();
    }

    /**
     * @throws IllegalStateException если {@code amount} больше {@link #available()};
     *                               баланс при этом не меняется
     */
    public void withdraw(Amount amount) {
        if (!available().isAtLeast(amount)) {
            throw new IllegalStateException("Недостаточно средств на счете " + id);
        }
        this.balance -= amount.kopecks();
    }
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
}
