package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AccountTest {

    private static final AccountId ID = new AccountId("ACC-1");

    @Test
    void новый_счёт_имеет_нулевой_баланс() {
        assertEquals(0, Account.debit(ID).balance());
        assertEquals(0, Account.credit(ID, Amount.rubles(500)).balance());
    }

    @Test
    void дебетовый_счёт_не_принимает_снятие_больше_баланса() {
        Account acc = Account.debit(ID);
        acc.deposit(Amount.rubles(100));

        assertThrows(IllegalStateException.class, () -> acc.withdraw(Amount.rubles(101)));
        assertEquals(Amount.rubles(100).kopecks(), acc.balance()); // состояние не тронуто
    }

    @Test
    void нулевое_пополнение_ничего_не_меняет() {
        Account acc = Account.debit(ID);
        acc.deposit(Amount.rubles(100));
        acc.deposit(Amount.ZERO);

        assertEquals(Amount.rubles(100).kopecks(), acc.balance());
    }

    @Test
    void нулевое_снятие_ничего_не_меняет() {
        Account acc = Account.debit(ID);
        acc.deposit(Amount.rubles(100));
        acc.withdraw(Amount.ZERO);

        assertEquals(Amount.rubles(100).kopecks(), acc.balance());
    }

    @Test
    void available_дебетового_равен_балансу() {
        Account acc = Account.debit(ID);
        acc.deposit(Amount.rubles(100));

        assertEquals(Amount.rubles(100), acc.available());
    }

    @Test
    void available_кредитного_учитывает_лимит() {
        Account acc = Account.credit(ID, Amount.rubles(500));
        acc.deposit(Amount.rubles(200));

        assertEquals(Amount.rubles(700), acc.available());
    }
}
