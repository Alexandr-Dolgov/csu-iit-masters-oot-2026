package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw01bank.Amount.rubles;

class BankTest {

    @Test
    void amount_неизменяем_неотрицателен_и_форматируется() {
        assertThat(new Amount(123_405).toString()).isEqualTo("1234.05 руб.");
        assertThat(rubles(10)).isEqualTo(new Amount(1000));
        assertThat(rubles(10).plus(rubles(5))).isEqualTo(rubles(15));
        assertThat(rubles(10).minus(rubles(4))).isEqualTo(rubles(6));
        assertThat(rubles(10).isAtLeast(rubles(10))).isTrue();
        assertThat(rubles(9).isAtLeast(rubles(10))).isFalse();

        assertThatThrownBy(() -> new Amount(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> rubles(5).minus(rubles(6))).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new Amount(Long.MAX_VALUE).plus(new Amount(1))).isInstanceOf(ArithmeticException.class);
        assertThatThrownBy(() -> Amount.rubles(Long.MAX_VALUE)).isInstanceOf(ArithmeticException.class);
    }

    @Test
    void account_равенство_по_id_и_инварианты_баланса() {
        Account a1 = Account.debit(new AccountId("ACC-1"));
        Account a2 = Account.credit(new AccountId("ACC-1"), rubles(500));
        a1.deposit(rubles(100));
        assertThat(a1).isEqualTo(a2).hasSameHashCodeAs(a2);

        Account debit = Account.debit(new AccountId("D-1"));
        assertThat(debit.available()).isEqualTo(Amount.ZERO);
        assertThatThrownBy(() -> debit.withdraw(new Amount(1)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(debit.balance()).isZero();

        Account credit = Account.credit(new AccountId("C-1"), rubles(1000));
        assertThat(credit.available()).isEqualTo(rubles(1000));
        credit.withdraw(rubles(600));
        assertThat(credit.balance()).isEqualTo(-60_000);
        assertThat(credit.available()).isEqualTo(rubles(400));

        assertThatThrownBy(() -> credit.withdraw(rubles(401)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(credit.balance()).isEqualTo(-60_000);
    }

    @Test
    void transfer_атомарен_при_выполнении_и_отмене() {
        Account from = Account.debit(new AccountId("A-1"));
        Account to = Account.debit(new AccountId("A-2"));
        from.deposit(rubles(500));

        assertThatThrownBy(() -> new Transfer(from, from, rubles(100)))
                .isInstanceOf(IllegalArgumentException.class);

        Transfer tooMuch = new Transfer(from, to, rubles(600));
        assertThatThrownBy(tooMuch::execute).isInstanceOf(IllegalStateException.class);
        assertThat(from.balance()).isEqualTo(50_000);
        assertThat(to.balance()).isZero();

        Transfer transfer = new Transfer(from, to, rubles(500));
        transfer.execute();
        to.withdraw(rubles(100));

        assertThatThrownBy(transfer::undo).isInstanceOf(IllegalStateException.class);
        assertThat(from.balance()).isZero();
        assertThat(to.balance()).isEqualTo(40_000);
    }

    @Test
    void transfer_убирает_снятие_если_зачисление_не_удалось() {
        Account from = Account.debit(new AccountId("A-1"));
        Account to = Account.debit(new AccountId("A-2"));

        from.deposit(new Amount(1));
        to.deposit(new Amount(Long.MAX_VALUE));

        Transfer transfer = new Transfer(from, to, new Amount(1));

        assertThatThrownBy(transfer::execute).isInstanceOf(ArithmeticException.class);

        assertThat(from.balance()).isEqualTo(1);
        assertThat(to.balance()).isEqualTo(Long.MAX_VALUE);
    }

    @Test
    void transfer_убирает_снятие_если_возврат_не_удался() {
        Account from = Account.debit(new AccountId("A-1"));
        Account to = Account.debit(new AccountId("A-2"));

        from.deposit(new Amount(Long.MAX_VALUE - 1));

        Transfer transfer = new Transfer(from, to, new Amount(1));
        transfer.execute();

        from.deposit(new Amount(2));

        assertThatThrownBy(transfer::undo).isInstanceOf(ArithmeticException.class);

        assertThat(from.balance()).isEqualTo(Long.MAX_VALUE);
        assertThat(to.balance()).isEqualTo(1);
    }

    @Test
    void ledger_не_запоминает_упавшие_и_сохраняет_неотменённые() {
        Account acc = Account.debit(new AccountId("A-1"));
        Ledger ledger = new Ledger();

        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);

        assertThatThrownBy(() -> ledger.run(new Withdraw(acc, rubles(100))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(ledger.size()).isZero();

        ledger.run(new Deposit(acc, rubles(500)));
        assertThat(ledger.size()).isEqualTo(1);
        acc.withdraw(rubles(200));

        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);
        assertThat(ledger.size()).isEqualTo(1);
        assertThat(acc.balance()).isEqualTo(30_000);

        acc.deposit(rubles(200));
        ledger.undoLast();
        assertThat(ledger.size()).isZero();
        assertThat(acc.balance()).isZero();
    }
}
