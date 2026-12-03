package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;


class WithdrawTest {

    private static final AccountId ID = new AccountId("ACC-1");

    @Test
    void выполнение_снимает_со_счёта() {
        Account acc = Account.debit(ID);
        acc.deposit(Amount.rubles(500));

        new Withdraw(acc, Amount.rubles(200)).execute();

        assertEquals(Amount.rubles(300).kopecks(), acc.balance());
    }

    @Test
    void отмена_возвращает_деньги() {
        Account acc = Account.debit(ID);
        acc.deposit(Amount.rubles(500));

        Command cmd = new Withdraw(acc, Amount.rubles(200));
        cmd.execute();
        cmd.undo();

        assertEquals(Amount.rubles(500).kopecks(), acc.balance());
    }

    @Test
    void снятие_больше_баланса_бросает_и_состояние_не_тронуто() {
        Account acc = Account.debit(ID);
        acc.deposit(Amount.rubles(100));

        Command cmd = new Withdraw(acc, Amount.rubles(101));

        assertThrows(IllegalStateException.class, cmd::execute);
        assertEquals(Amount.rubles(100).kopecks(), acc.balance());
    }

    @Test
    void снятие_с_кредитного_уходит_в_долг() {
        Account acc = Account.credit(ID, Amount.rubles(500));

        new Withdraw(acc, Amount.rubles(200)).execute();

        assertEquals(-20000, acc.balance());
    }

    @Test
    void отмена_снятия_с_кредитного_восстанавливает_долг() {
        Account acc = Account.credit(ID, Amount.rubles(500));

        Command cmd = new Withdraw(acc, Amount.rubles(200));
        cmd.execute();
        cmd.undo();

        assertEquals(0, acc.balance());
    }

    @Test
    void отмена_снятия_с_кредитного_восстанавливает_и_баланс_и_долг() {
        Account acc = Account.credit(ID, Amount.rubles(500));
        acc.deposit(Amount.rubles(100));

        Command cmd = new Withdraw(acc, Amount.rubles(300)); // 100 своих + 200 кредитных
        cmd.execute();
        assertEquals(-20000, acc.balance());

        cmd.undo();
        assertEquals(10000, acc.balance());
    }

    @Test
    void снятие_за_пределами_лимита_бросает() {
        Account acc = Account.credit(ID, Amount.rubles(500));

        Command cmd = new Withdraw(acc, Amount.rubles(501));

        assertThrows(IllegalStateException.class, cmd::execute);
        assertEquals(0, acc.balance());
    }

    @Test
    void через_журнал_неудачное_снятие_не_попадает_в_историю() {
        Account acc = Account.debit(ID);
        Ledger ledger = new Ledger();

        assertThrows(IllegalStateException.class,
                () -> ledger.run(new Withdraw(acc, Amount.rubles(100))));
        assertEquals(0, ledger.size());
    }
}
