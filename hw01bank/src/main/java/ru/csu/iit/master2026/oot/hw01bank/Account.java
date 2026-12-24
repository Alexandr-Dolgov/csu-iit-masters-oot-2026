package ru.csu.iit.master2026.oot.hw01bank;

public final class Account {
    private final AccountId id;
    private long balanceKopecks;
    private final long limitKopecks; // 0 для дебетового счёта

    private Account(AccountId id, long limitKopecks) {
        this.id = id;
        this.balanceKopecks = 0;
        this.limitKopecks = limitKopecks;
    }

    public static Account debit(AccountId id) {
        return new Account(id, 0);
    }

    public static Account credit(AccountId id, Amount limit) {
        return new Account(id, limit.kopecks());
    }

    public AccountId id() {
        return id;
    }

    public long balance() {
        return balanceKopecks;
    }

    public Amount available() {
        // Доступно = текущий баланс + лимит (для дебетового лимит = 0)
        return new Amount(balanceKopecks + limitKopecks);
    }

    public void deposit(Amount amount) {
        this.balanceKopecks += amount.kopecks();
    }

    public void withdraw(Amount amount) {
        if (balanceKopecks - amount.kopecks() < -limitKopecks) {
            throw new IllegalStateException("Недостаточно средств для снятия");
        }
        this.balanceKopecks -= amount.kopecks();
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