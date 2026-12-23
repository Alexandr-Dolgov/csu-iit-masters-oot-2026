package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TransferTest {

    private static final AccountId A = new AccountId("A");
    private static final AccountId B = new AccountId("B");

    @Test
    void выполнение_переводит_деньги() {
        Account from = Account.debit(A);
        Account to   = Account.debit(B);
        from.deposit(Amount.rubles(1000));

        new Transfer(from, to, Amount.rubles(400)).execute();

        assertEquals(Amount.rubles(600).kopecks(), from.balance());
        assertEquals(Amount.rubles(400).kopecks(), to.balance());
    }

    @Test
    void отмена_возвращает_деньги_на_исходный_счёт() {
        Account from = Account.debit(A);
        Account to   = Account.debit(B);
        from.deposit(Amount.rubles(1000));

        Command cmd = new Transfer(from, to, Amount.rubles(400));
        cmd.execute();
        cmd.undo();

        assertEquals(Amount.rubles(1000).kopecks(), from.balance());
        assertEquals(0, to.balance());
    }

    @Test
    void перевод_требует_достаточно_средств_на_источнике() {
        Account from = Account.debit(A);
        Account to   = Account.debit(B);
        from.deposit(Amount.rubles(100));

        Command cmd = new Transfer(from, to, Amount.rubles(200));

        assertThrows(IllegalStateException.class, cmd::execute);
        assertEquals(Amount.rubles(100).kopecks(), from.balance());
        assertEquals(0, to.balance()); // получатель не тронут
    }

    @Test
    void перевод_с_кредитного_уходит_в_долг() {
        Account from = Account.credit(A, Amount.rubles(500));
        Account to   = Account.debit(B);

        new Transfer(from, to, Amount.rubles(300)).execute();

        assertEquals(-30000, from.balance());
        assertEquals(Amount.rubles(300).kopecks(), to.balance());
    }

    @Test
    void отмена_перевода_с_кредитного_восстанавливает_долг() {
        Account from = Account.credit(A, Amount.rubles(500));
        Account to   = Account.debit(B);

        Command cmd = new Transfer(from, to, Amount.rubles(300));
        cmd.execute();
        cmd.undo();

        assertEquals(0, from.balance());
        assertEquals(0, to.balance());
    }

    @Test
    void перевод_на_кредитный_сначала_гасит_долг_получателя() {
        Account from = Account.debit(A);
        Account to   = Account.credit(B, Amount.rubles(500));
        from.deposit(Amount.rubles(1000));
        to.withdraw(Amount.rubles(200)); // долг получателя 200

        new Transfer(from, to, Amount.rubles(500)).execute();

        assertEquals(Amount.rubles(300).kopecks(), to.balance());
        assertEquals(Amount.rubles(500).kopecks(), from.balance());
    }

    @Test
    void отмена_перевода_на_кредитный_восстанавливает_сложное_состояние() {
        Account from = Account.debit(A);
        Account to   = Account.credit(B, Amount.rubles(500));
        from.deposit(Amount.rubles(1000));
        to.withdraw(Amount.rubles(200)); // долг 200

        Command cmd = new Transfer(from, to, Amount.rubles(500));
        cmd.execute();
        cmd.undo();

        assertEquals(-20000, to.balance());

        assertEquals(Amount.rubles(1000).kopecks(), from.balance());
    }

    @Test
    void отмена_перевода_при_нехватке_средств_у_получателя_бросает() {
        // Известное ограничение дизайна: undo не может «отмотать» уже потраченные деньги
        Account from = Account.debit(A);
        Account to   = Account.debit(B);
        from.deposit(Amount.rubles(1000));

        Command cmd = new Transfer(from, to, Amount.rubles(400));
        cmd.execute();
        to.withdraw(Amount.rubles(400)); // получатель всё потратил

        assertThrows(RuntimeException.class, cmd::undo);
        assertEquals(Amount.rubles(600).kopecks(), from.balance()); // источник не тронут
        assertEquals(0, to.balance());   // получатель тоже
    }

    @Test
    void неудачный_перевод_не_попадает_в_журнал() {
        Account from = Account.debit(A);
        Account to   = Account.debit(B);
        Ledger ledger = new Ledger();

        assertThrows(IllegalStateException.class,
                () -> ledger.run(new Transfer(from, to, Amount.rubles(100))));
        assertEquals(0, ledger.size());
    }

    @Test
    void цепочка_переводов_и_их_отмена_восстанавливает_все_счета() {
        Account a = Account.debit(new AccountId("A"));
        Account b = Account.debit(new AccountId("B"));
        Account c = Account.debit(new AccountId("C"));
        a.deposit(Amount.rubles(1000));
        Ledger ledger = new Ledger();

        ledger.run(new Transfer(a, b, Amount.rubles(300)));
        ledger.run(new Transfer(b, c, Amount.rubles(100)));
        ledger.run(new Deposit(c, Amount.rubles(50)));

        // a=700, b=200, c=150
        assertEquals(Amount.rubles(700).kopecks(), a.balance());
        assertEquals(Amount.rubles(200).kopecks(), b.balance());
        assertEquals(Amount.rubles(150).kopecks(), c.balance());

        ledger.undoLast();  // Deposit c  → c=100
        ledger.undoLast();  // Transfer b→c → b=300, c=0
        ledger.undoLast();  // Transfer a→b → a=1000, b=0

        assertEquals(Amount.rubles(1000).kopecks(), a.balance());
        assertEquals(0, b.balance());
        assertEquals(0, c.balance());
        assertEquals(0, ledger.size());
    }

    @Test
    void перевод_между_счетами_одного_владельца_не_меняет_суммарный_баланс() {
        Account from = Account.debit(A);
        Account to   = Account.debit(B);
        from.deposit(Amount.rubles(1000));

        new Transfer(from, to, Amount.rubles(400)).execute();

        assertEquals(from.balance() + to.balance(), Amount.rubles(1000).kopecks());
    }
}
