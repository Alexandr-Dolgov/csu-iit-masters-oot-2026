package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TransferTest {
    private final AccountId id1 = new AccountId("111");
    private final AccountId id2 = new AccountId("222");

    @Test
    void successfulTransfer() {
        Account from = Account.debit(id1);
        Account to = Account.debit(id2);
        from.deposit(Amount.rubles(100));

        Transfer transfer = new Transfer(from, to, Amount.rubles(30));
        transfer.execute();

        assertEquals(7000, from.balance());
        assertEquals(3000, to.balance());
    }

    @Test
    void transferToSameAccountThrows() {
        Account acc = Account.debit(id1);
        assertThrows(IllegalArgumentException.class, () -> new Transfer(acc, acc, Amount.rubles(10)));
    }

    @Test
    void transferInsufficientFundsThrowsAndIsAtomic() {
        Account from = Account.debit(id1);
        Account to = Account.debit(id2);
        from.deposit(Amount.rubles(50));

        Transfer transfer = new Transfer(from, to, Amount.rubles(60));
        assertThrows(IllegalStateException.class, transfer::execute);

        // Атомарность: балансы не должны измениться
        assertEquals(5000, from.balance());
        assertEquals(0, to.balance());
    }

    @Test
    void transferUndo() {
        Account from = Account.debit(id1);
        Account to = Account.debit(id2);
        from.deposit(Amount.rubles(100));

        Transfer transfer = new Transfer(from, to, Amount.rubles(30));
        transfer.execute();
        transfer.undo();

        assertEquals(10000, from.balance());
        assertEquals(0, to.balance());
    }
}