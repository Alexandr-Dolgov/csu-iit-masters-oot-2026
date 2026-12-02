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
public abstract sealed class Account {

    private final AccountId id;
    protected Amount balance;

    protected Account(AccountId id) {
        this.id = Objects.requireNonNull(id, "id");
        this.balance = Amount.ZERO;
    }

    private final static class DebitAccount extends Account {

        DebitAccount(AccountId id) {
            super(id);
        }

        @Override
        public Amount available() {
            return new Amount(balance());
        }

        @Override
        public void onDeposit(Amount amount) {
            this.balance = this.balance.plus(amount);
        }

        @Override
        public void onWithdraw(Amount amount) {
            this.balance = this.balance.minus(amount);
        }
    }

    private final static class CreditAccount extends Account {
        private final Amount limit;
        private Amount creditUsed = Amount.ZERO;

        CreditAccount(AccountId id, Amount limit) {
            super(id);
            this.limit = limit;
        }

        @Override
        public Amount available() {
            return balance.plus(limit.minus(creditUsed));
        }

        @Override
        public void onDeposit(Amount amount) {
            Objects.requireNonNull(amount, "amount");
            if (amount.equals(Amount.ZERO)) return;

            Amount repay = Amount.min(amount, creditUsed);
            creditUsed = creditUsed.minus(repay);
            balance = balance.plus(amount.minus(repay));
        }

        @Override
        public void onWithdraw(Amount amount) {
            Amount fromBalance = Amount.min(amount, balance);
            balance = balance.minus(fromBalance);
            creditUsed = creditUsed.plus(amount.minus(fromBalance));
        }

        @Override
        public long balance() {
            return balance.kopecks() - creditUsed.kopecks();
        }
    }

    /**
     * Дебетовый счёт с нулевым балансом.
     */
    public static Account debit(AccountId id) {
        return new DebitAccount(id);
    }

    /**
     * Кредитный счёт с нулевым балансом и лимитом {@code limit}.
     */
    public static Account credit(AccountId id, Amount limit) {
        return new CreditAccount(id, limit);
    }

    public final AccountId id() {
        return id;
    }

    /**
     * Баланс в копейках; отрицательный — только у кредитного счёта.
     */
    public long balance() {
        return balance.kopecks();
    }

    /**
     * Сколько можно снять прямо сейчас, не нарушив инвариант счёта.
     */
    public abstract Amount available();

    public final void deposit(Amount amount) {
        Objects.requireNonNull(amount, "amount");
        if (amount.equals(Amount.ZERO)) return;

        onDeposit(amount);
    }

    protected abstract void onDeposit(Amount amount);

    /**
     * @throws IllegalStateException если {@code amount} больше {@link #available()};
     *                               баланс при этом не меняется
     */
    public final void withdraw(Amount amount) {
        Objects.requireNonNull(amount, "amount");
        if (amount.equals(Amount.ZERO)) return;
        if (amount.compareTo(available()) > 0) {
            throw new IllegalStateException("Запрошено больше средств, чем есть на счету");
        }

        onWithdraw(amount);
    }

    protected abstract void onWithdraw(Amount amount);
}
