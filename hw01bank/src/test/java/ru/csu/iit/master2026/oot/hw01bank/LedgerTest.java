package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LedgerTest {
    private final AccountId id1 = new AccountId("111");
    private final AccountId id2 = new AccountId("222");

    @Test
    void runAndUndoDeposit() {
        Account acc = Account.debit(id1);
        Ledger ledger = new Ledger();

        ledger.run(new Deposit(acc, Amount.rubles(100)));
        assertEquals(1, ledger.size());
        assertEquals(10000, acc.balance());

        ledger.undoLast();
        assertEquals(0, ledger.size());
        assertEquals(0, acc.balance());
    }

    @Test
    void undoEmptyLedgerThrows() {
        Ledger ledger = new Ledger();
        assertThrows(IllegalStateException.class, ledger::undoLast);
    }

    @Test
    void failingUndoRemainsInLedger() {
        // Corner case: отмена перевода, когда целевой счет уже потратил деньги и не может их вернуть
        Account from = Account.debit(id1);
        Account to = Account.debit(id2);
        from.deposit(Amount.rubles(100));

        Ledger ledger = new Ledger();
        Transfer transfer = new Transfer(from, to, Amount.rubles(50));

        ledger.run(transfer); // from=50, to=50
        assertEquals(1, ledger.size());

        // Снимаем все деньги с целевого счета напрямую, чтобы сломать будущую отмену перевода
        to.withdraw(Amount.rubles(50)); // to=0

        // Попытка отмены перевода должна выбросить исключение, так как 'to' не может вернуть 50
        assertThrows(IllegalStateException.class, ledger::undoLast);

        // Corner case проверен: команда ДОЛЖНА остаться в журнале!
        assertEquals(1, ledger.size());

        // Балансы должны остаться как после снятия (отмена не сработала частично)
        assertEquals(5000, from.balance());
        assertEquals(0, to.balance());
    }
}