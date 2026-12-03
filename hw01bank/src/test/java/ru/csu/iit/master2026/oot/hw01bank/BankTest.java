package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class BankTest {

    private final Account anna = Account.debit(new AccountId("40817-001"));
    private final Account boris = Account.credit(new AccountId("40817-002"), Amount.rubles(1000));
    private final Ledger ledger = new Ledger();

    @Test
    void amount_отрицательная_сумма_запрещена() {
        assertThatThrownBy(() -> new Amount(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void amount_minus_ниже_нуля_запрещён() {
        assertThatThrownBy(() -> new Amount(100).minus(new Amount(101)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void amount_равен_по_значению() {
        assertThat(Amount.rubles(5)).isEqualTo(new Amount(500));
        assertThat(Amount.rubles(5).hashCode()).isEqualTo(new Amount(500).hashCode());
        assertThat(Amount.rubles(5)).isNotEqualTo(new Amount(501));
    }

    @Test
    void amount_арифметика_и_сравнение() {
        Amount a = Amount.rubles(10);
        Amount b = new Amount(250);

        assertThat(a.plus(b)).isEqualTo(new Amount(1250));
        assertThat(a.minus(b)).isEqualTo(new Amount(750));
        assertThat(a.minus(a)).isEqualTo(Amount.ZERO);
        assertThat(a.isAtLeast(b)).isTrue();
        assertThat(a.isAtLeast(a)).isTrue();
        assertThat(b.isAtLeast(a)).isFalse();
        assertThat(Amount.rubles(7).kopecks()).isEqualTo(700);
    }

    @Test
    void amount_toString_с_ведущим_нулём_у_копеек() {
        assertThat(new Amount(123_405).toString()).isEqualTo("1234.05 руб.");
        assertThat(new Amount(5).toString()).isEqualTo("0.05 руб.");
        assertThat(Amount.ZERO.toString()).isEqualTo("0.00 руб.");
    }

    // --------------------------------------------------------------- Account

    @Test
    void дебетовый_счёт_не_уходит_в_минус_и_баланс_не_меняется() {
        anna.deposit(Amount.rubles(100));

        assertThatThrownBy(() -> anna.withdraw(Amount.rubles(101)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(anna.balance()).isEqualTo(10_000);
    }

    @Test
    void дебетовый_счёт_можно_опустошить_ровно_до_нуля() {
        anna.deposit(Amount.rubles(100));
        anna.withdraw(Amount.rubles(100));

        assertThat(anna.balance()).isZero();
        assertThat(anna.available()).isEqualTo(Amount.ZERO);
    }

    @Test
    void кредитный_счёт_уходит_в_минус_ровно_до_лимита_но_не_дальше() {
        boris.withdraw(Amount.rubles(1000));

        assertThat(boris.balance()).isEqualTo(-100_000);
        assertThat(boris.available()).isEqualTo(Amount.ZERO);

        assertThatThrownBy(() -> boris.withdraw(new Amount(1)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(boris.balance()).isEqualTo(-100_000);
    }

    @Test
    void available_учитывает_лимит_и_баланс() {
        assertThat(anna.available()).isEqualTo(Amount.ZERO);
        assertThat(boris.available()).isEqualTo(Amount.rubles(1000));

        anna.deposit(Amount.rubles(30));
        boris.deposit(Amount.rubles(30));

        assertThat(anna.available()).isEqualTo(Amount.rubles(30));
        assertThat(boris.available()).isEqualTo(Amount.rubles(1030));
    }

    @Test
    void счета_равны_по_номеру_а_не_по_балансу() {
        Account same = Account.debit(new AccountId("40817-001"));
        anna.deposit(Amount.rubles(500));

        assertThat(same).isEqualTo(anna);
        assertThat(same.hashCode()).isEqualTo(anna.hashCode());
        assertThat(boris).isNotEqualTo(anna);
    }

    // ------------------------------------------------------ Deposit / Withdraw

    @Test
    void пополнение_и_его_отмена() {
        Deposit deposit = new Deposit(anna, Amount.rubles(100));

        deposit.execute();
        assertThat(anna.balance()).isEqualTo(10_000);

        deposit.undo();
        assertThat(anna.balance()).isZero();
    }

    @Test
    void отмена_пополнения_когда_деньги_уже_потрачены() {
        Deposit deposit = new Deposit(anna, Amount.rubles(100));
        deposit.execute();
        anna.withdraw(Amount.rubles(100));

        assertThatThrownBy(deposit::undo).isInstanceOf(IllegalStateException.class);

        assertThat(anna.balance()).isZero();
    }

    @Test
    void снятие_и_его_отмена() {
        anna.deposit(Amount.rubles(100));
        Withdraw withdraw = new Withdraw(anna, Amount.rubles(40));

        withdraw.execute();
        assertThat(anna.balance()).isEqualTo(6_000);

        withdraw.undo();
        assertThat(anna.balance()).isEqualTo(10_000);
    }

    @Test
    void снятие_без_денег_падает_и_баланс_не_меняется() {
        anna.deposit(Amount.rubles(10));

        assertThatThrownBy(() -> new Withdraw(anna, Amount.rubles(11)).execute())
                .isInstanceOf(IllegalStateException.class);

        assertThat(anna.balance()).isEqualTo(1_000);
    }

    // -------------------------------------------------------------- Transfer

    @Test
    void перевод_на_тот_же_счёт_запрещён() {
        assertThatThrownBy(() -> new Transfer(anna, anna, Amount.rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void перевод_на_счёт_с_тем_же_номером_запрещён() {
        Account twin = Account.debit(new AccountId("40817-001"));

        assertThatThrownBy(() -> new Transfer(anna, twin, Amount.rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void перевод_без_денег_не_меняет_ни_один_счёт() {
        anna.deposit(Amount.rubles(10));

        assertThatThrownBy(() -> new Transfer(anna, boris, Amount.rubles(11)).execute())
                .isInstanceOf(IllegalStateException.class);

        assertThat(anna.balance()).isEqualTo(1_000);
        assertThat(boris.balance()).isZero();
    }

    @Test
    void перевод_с_кредитного_счёта_в_пределах_лимита() {
        new Transfer(boris, anna, Amount.rubles(1000)).execute();

        assertThat(boris.balance()).isEqualTo(-100_000);
        assertThat(anna.balance()).isEqualTo(100_000);
    }

    @Test
    void отмена_перевода_когда_у_получателя_нет_денег_не_меняет_ни_один_счёт() {
        anna.deposit(Amount.rubles(100));
        Transfer transfer = new Transfer(anna, boris, Amount.rubles(100));
        transfer.execute();
        boris.withdraw(Amount.rubles(1100)); // кредитный счёт ушёл в минус до лимита

        assertThatThrownBy(transfer::undo).isInstanceOf(IllegalStateException.class);

        assertThat(anna.balance()).isZero();
        assertThat(boris.balance()).isEqualTo(-100_000);
    }

    // ---------------------------------------------------------------- Ledger

    @Test
    void ledger_запоминает_выполненные_команды() {
        ledger.run(new Deposit(anna, Amount.rubles(100)));
        ledger.run(new Withdraw(anna, Amount.rubles(30)));

        assertThat(ledger.size()).isEqualTo(2);

        ledger.undoLast();

        assertThat(ledger.size()).isEqualTo(1);
    }

    @Test
    void упавшая_команда_не_попадает_в_журнал() {
        assertThatThrownBy(() -> ledger.run(new Withdraw(anna, Amount.rubles(1))))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> ledger.run(new Transfer(anna, boris, Amount.rubles(1))))
                .isInstanceOf(IllegalStateException.class);

        assertThat(ledger.size()).isZero();
        assertThat(anna.balance()).isZero();
        assertThat(boris.balance()).isZero();
    }

    @Test
    void отмена_в_пустом_журнале() {
        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void упавшая_отмена_оставляет_команду_в_журнале() {
        ledger.run(new Deposit(anna, Amount.rubles(100)));
        anna.withdraw(Amount.rubles(100)); // мимо журнала: пополнение отменить уже нельзя

        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);

        assertThat(ledger.size()).isEqualTo(1);
        assertThat(anna.balance()).isZero();

        anna.deposit(Amount.rubles(100)); // деньги вернулись, теперь отмена проходит
        ledger.undoLast();

        assertThat(ledger.size()).isZero();
        assertThat(anna.balance()).isZero();
    }

    @Test
    void цепочка_команд_откатывается_в_обратном_порядке() {
        ledger.run(new Deposit(anna, Amount.rubles(500)));
        ledger.run(new Transfer(anna, boris, Amount.rubles(200)));
        ledger.run(new Withdraw(boris, Amount.rubles(50)));

        assertThat(anna.balance()).isEqualTo(30_000);
        assertThat(boris.balance()).isEqualTo(15_000);

        ledger.undoLast(); // отменили снятие
        assertThat(boris.balance()).isEqualTo(20_000);

        ledger.undoLast(); // отменили перевод
        assertThat(anna.balance()).isEqualTo(50_000);
        assertThat(boris.balance()).isZero();

        ledger.undoLast(); // отменили пополнение
        assertThat(anna.balance()).isZero();
        assertThat(ledger.size()).isZero();
    }
}
