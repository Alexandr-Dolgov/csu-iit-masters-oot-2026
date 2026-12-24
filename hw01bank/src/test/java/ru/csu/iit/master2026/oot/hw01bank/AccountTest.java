package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AccountTest {
    private final AccountId id1 = new AccountId("111");
    private final AccountId id2 = new AccountId("222");

    @Test
    void debitAccountStartsAtZero() {
        Account acc = Account.debit(id1);
        assertEquals(0, acc.balance());
        assertEquals(Amount.ZERO, acc.available());
    }

    @Test
    void creditAccountStartsAtZeroWithLimit() {
        Account acc = Account.credit(id1, Amount.rubles(100));
        assertEquals(0, acc.balance());
        assertEquals(Amount.rubles(100), acc.available());
    }

    @Test
    void debitWithdrawBeyondZeroThrowsAndDoesNotChangeBalance() {
        Account acc = Account.debit(id1);
        acc.deposit(Amount.rubles(50));

        assertThrows(IllegalStateException.class, () -> acc.withdraw(Amount.rubles(51)));
        assertEquals(5000, acc.balance()); // Баланс не изменился!
    }

    @Test
    void creditWithdrawBeyondLimitThrowsAndDoesNotChangeBalance() {
        Account acc = Account.credit(id1, Amount.rubles(100));

        assertThrows(IllegalStateException.class, () -> acc.withdraw(Amount.rubles(101)));
        assertEquals(0, acc.balance()); // Баланс не изменился!
    }

    @Test
    void accountsEqualById() {
        Account acc1 = Account.debit(id1);
        Account acc2 = Account.debit(id1);
        Account acc3 = Account.debit(id2);
        assertEquals(acc1, acc2);
        assertNotEquals(acc1, acc3);
    }
}