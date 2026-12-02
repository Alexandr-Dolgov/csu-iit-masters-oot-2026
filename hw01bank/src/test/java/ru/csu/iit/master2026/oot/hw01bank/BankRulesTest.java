package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BankRulesTest {

    @Test
    void сумма_равна_по_копейкам_и_печатается_в_рублях() {
        Amount amount = new Amount(123_405);

        assertThat(amount).isEqualTo(new Amount(123_405));
        assertThat(amount).isNotEqualTo(Amount.rubles(1234));
        assertThat(amount.toString()).isEqualTo("1234.05 руб.");
        assertThat(amount.plus(new Amount(95))).isEqualTo(Amount.rubles(1235));
        assertThat(amount.isAtLeast(Amount.rubles(1234))).isTrue();
    }

    @Test
    void отрицательная_сумма_и_переполнение_запрещены() {
        assertThatThrownBy(() -> new Amount(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Amount.rubles(1).minus(Amount.rubles(2)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Amount(Long.MAX_VALUE).plus(new Amount(1)))
                .isInstanceOf(ArithmeticException.class);
        assertThatThrownBy(() -> Amount.rubles(Long.MAX_VALUE))
                .isInstanceOf(ArithmeticException.class);
    }

    @Test
    void счета_с_одним_номером_равны_при_разном_балансе() {
        AccountId id = new AccountId("40817-001");
        Account first = Account.debit(id);
        Account second = Account.debit(id);
        first.deposit(Amount.rubles(10));

        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
        assertThat(first.balance()).isEqualTo(1_000);
        assertThat(second.balance()).isZero();
    }

    @Test
    void снятие_сверх_доступного_не_меняет_баланс() {
        Account debit = Account.debit(new AccountId("40817-010"));
        debit.deposit(Amount.rubles(40));

        assertThatThrownBy(() -> debit.withdraw(Amount.rubles(41)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(debit.balance()).isEqualTo(4_000);
        assertThat(debit.available()).isEqualTo(Amount.rubles(40));
    }

    @Test
    void отмена_пополнения_без_средств_оставляет_баланс() {
        Account account = Account.debit(new AccountId("40817-011"));
        Deposit deposit = new Deposit(account, Amount.rubles(30));
        deposit.execute();
        account.withdraw(Amount.rubles(30));

        assertThatThrownBy(deposit::undo).isInstanceOf(IllegalStateException.class);
        assertThat(account.balance()).isZero();
    }

    @Test
    void журнал_помнит_только_успешные_команды() {
        Account account = Account.debit(new AccountId("40817-012"));
        Ledger ledger = new Ledger();

        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);

        assertThatThrownBy(() -> ledger.run(new Withdraw(account, Amount.rubles(1))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(ledger.size()).isZero();
        assertThat(account.balance()).isZero();

        ledger.run(new Deposit(account, Amount.rubles(10)));
        account.withdraw(Amount.rubles(10));

        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);
        assertThat(ledger.size()).isEqualTo(1);
        assertThat(account.balance()).isZero();
    }

    @Test
    void перевод_на_тот_же_счёт_запрещён_в_конструкторе() {
        Account account = Account.debit(new AccountId("40817-013"));
        Account sameId = Account.debit(account.id());

        assertThatThrownBy(() -> new Transfer(account, account, Amount.rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Transfer(account, sameId, Amount.rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(account.balance()).isZero();
    }

    @Test
    void нехватка_средств_не_меняет_ни_один_счёт() {
        Account from = Account.debit(new AccountId("40817-014"));
        Account to = Account.debit(new AccountId("40817-015"));
        from.deposit(Amount.rubles(50));
        to.deposit(Amount.rubles(20));
        Transfer transfer = new Transfer(from, to, Amount.rubles(51));

        assertThatThrownBy(transfer::execute).isInstanceOf(IllegalStateException.class);
        assertThat(from.balance()).isEqualTo(5_000);
        assertThat(to.balance()).isEqualTo(2_000);
    }

    @Test
    void переполнение_получателя_не_меняет_ни_один_счёт() {
        Account from = Account.debit(new AccountId("40817-016"));
        Account to = Account.debit(new AccountId("40817-017"));
        from.deposit(new Amount(100));
        to.deposit(new Amount(Long.MAX_VALUE - 50));
        Transfer transfer = new Transfer(from, to, new Amount(100));

        assertThatThrownBy(transfer::execute).isInstanceOf(IllegalStateException.class);
        assertThat(from.balance()).isEqualTo(100);
        assertThat(to.balance()).isEqualTo(Long.MAX_VALUE - 50);
    }

    @Test
    void отмена_перевода_без_средств_у_получателя_оставляет_оба_счёта() {
        Account from = Account.debit(new AccountId("40817-018"));
        Account to = Account.debit(new AccountId("40817-019"));
        Ledger ledger = new Ledger();
        ledger.run(new Deposit(from, Amount.rubles(80)));
        ledger.run(new Transfer(from, to, Amount.rubles(30)));
        to.withdraw(Amount.rubles(30));

        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);
        assertThat(ledger.size()).isEqualTo(2);
        assertThat(from.balance()).isEqualTo(5_000);
        assertThat(to.balance()).isZero();
    }

    @Test
    void отмена_перевода_при_переполнении_отправителя_оставляет_оба_счёта() {
        Account from = Account.debit(new AccountId("40817-020"));
        Account to = Account.debit(new AccountId("40817-021"));
        Transfer transfer = new Transfer(from, to, new Amount(100));
        from.deposit(new Amount(1_000));
        transfer.execute();
        from.deposit(new Amount(Long.MAX_VALUE - from.balance()));

        assertThatThrownBy(transfer::undo).isInstanceOf(IllegalStateException.class);
        assertThat(from.balance()).isEqualTo(Long.MAX_VALUE);
        assertThat(to.balance()).isEqualTo(100);
    }
}
