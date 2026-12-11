package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DepositTest {

    private static final AccountId ID = new AccountId("ACC-1");

    @Test
    void выполнение_пополняет_счёт() {
        Account acc = Account.debit(ID);
        Command cmd = new Deposit(acc, Amount.rubles(100));

        cmd.execute();

        assertEquals(Amount.rubles(100).kopecks(), acc.balance());
    }

    @Test
    void отмена_возвращает_баланс() {
        Account acc = Account.debit(ID);
        acc.deposit(Amount.rubles(50));

        Command cmd = new Deposit(acc, Amount.rubles(100));
        cmd.execute();
        cmd.undo();

        assertEquals(Amount.rubles(50).kopecks(), acc.balance());
    }

    @Test
    void выполнение_и_отмена_не_теряют_деньги() {
        // Пополнение на дебетовом счёте, где уже что-то лежит
        Account acc = Account.debit(ID);
        acc.deposit(Amount.rubles(1000));

        Command cmd = new Deposit(acc, Amount.rubles(500));
        cmd.execute();
        cmd.undo();

        assertEquals(Amount.rubles(1000).kopecks(), acc.balance());
    }

    @Test
    void через_журнал_пополнение_можно_отменить() {
        Account acc = Account.debit(ID);
        Ledger ledger = new Ledger();

        ledger.run(new Deposit(acc, Amount.rubles(100)));
        assertEquals(Amount.rubles(100).kopecks(), acc.balance());

        ledger.undoLast();
        assertEquals(0, acc.balance());
        assertEquals(0, ledger.size());
    }

    @Test
    void отмена_пополнения_после_снятия_бросает_не_трогает_счёт_и_журнал() {
        Account acc = Account.debit(ID);
        Ledger ledger = new Ledger();

        // Пополнили на 100 и запомнили команду в журнале
        ledger.run(new Deposit(acc, Amount.rubles(100)));
        assertEquals(Amount.rubles(100).kopecks(), acc.balance());
        assertEquals(1, ledger.size());

        // Потратили часть денег: undo пополнения теперь невозможен
        acc.withdraw(Amount.rubles(60));
        assertEquals(Amount.rubles(40).kopecks(), acc.balance());

        // Попытка отмены должна упасть...
        assertThrows(RuntimeException.class, ledger::undoLast);

        // ...не изменив ни счёт, ни журнал
        assertEquals(Amount.rubles(40).kopecks(), acc.balance());
        assertEquals(1, ledger.size());
    }
}
