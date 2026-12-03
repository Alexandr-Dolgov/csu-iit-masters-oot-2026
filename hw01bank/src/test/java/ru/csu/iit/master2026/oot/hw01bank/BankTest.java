package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BankTest {

    @Test
    void amount_неизменяемый_значимый_объект_без_отрицательных_значений() {
        assertThatThrownBy(() -> new Amount(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Amount.rubles(-1)).isInstanceOf(IllegalArgumentException.class);

        Amount a = new Amount(123_405);
        Amount b = new Amount(123_405);
        assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
        assertThat(a.toString()).isEqualTo("1234.05 руб.");
        assertThat(Amount.ZERO.toString()).isEqualTo("0.00 руб.");

        assertThat(Amount.rubles(10).plus(new Amount(50))).isEqualTo(new Amount(1050));
        assertThat(Amount.rubles(10).minus(Amount.rubles(4))).isEqualTo(Amount.rubles(6));
        assertThatThrownBy(() -> Amount.rubles(4).minus(Amount.rubles(5)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(Amount.rubles(5).isAtLeast(Amount.rubles(5))).isTrue();
        assertThat(Amount.rubles(4).isAtLeast(Amount.rubles(5))).isFalse();
    }

    @Test
    void счета_равны_по_номеру_и_соблюдают_лимиты() {
        AccountId id = new AccountId("40817-100");
        Account debit = Account.debit(id);
        Account sameIdCredit = Account.credit(id, Amount.rubles(500));
        debit.deposit(Amount.rubles(100));

        assertThat(debit).isEqualTo(sameIdCredit).hasSameHashCodeAs(sameIdCredit);
        assertThat(debit.available()).isEqualTo(Amount.rubles(100));

        assertThatThrownBy(() -> debit.withdraw(Amount.rubles(101)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(debit.balance()).isEqualTo(10_000);

        Account credit = Account.credit(new AccountId("40817-200"), Amount.rubles(1000));
        assertThat(credit.available()).isEqualTo(Amount.rubles(1000));
        credit.withdraw(Amount.rubles(700));
        assertThat(credit.balance()).isEqualTo(-70_000);
        assertThat(credit.available()).isEqualTo(Amount.rubles(300));

        assertThatThrownBy(() -> credit.withdraw(Amount.rubles(301)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(credit.balance()).isEqualTo(-70_000);

        credit.deposit(Amount.rubles(1000));
        assertThat(credit.balance()).isEqualTo(30_000);
        assertThat(credit.available()).isEqualTo(Amount.rubles(1300));
    }

    @Test
    void перевод_на_тот_же_счёт_запрещён() {
        Account a = Account.debit(new AccountId("40817-001"));
        Account sameId = Account.debit(new AccountId("40817-001"));

        assertThatThrownBy(() -> new Transfer(a, a, Amount.rubles(10)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Transfer(a, sameId, Amount.rubles(10)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void перевод_атомарен_при_ошибке_выполнения_и_отмены() {
        Account from = Account.debit(new AccountId("40817-001"));
        Account to = Account.debit(new AccountId("40817-002"));
        from.deposit(Amount.rubles(100));

        Transfer tooMuch = new Transfer(from, to, Amount.rubles(150));
        assertThatThrownBy(tooMuch::execute).isInstanceOf(IllegalStateException.class);
        assertThat(from.balance()).isEqualTo(10_000);
        assertThat(to.balance()).isZero();

        Transfer valid = new Transfer(from, to, Amount.rubles(100));
        valid.execute();
        to.withdraw(Amount.rubles(40));

        assertThatThrownBy(valid::undo).isInstanceOf(IllegalStateException.class);
        assertThat(from.balance()).isZero();
        assertThat(to.balance()).isEqualTo(6_000);
    }

    @Test
    void отмена_пополнения_когда_денег_нет_бросает_исключение_без_изменения_баланса() {
        Account account = Account.debit(new AccountId("40817-001"));
        Deposit deposit = new Deposit(account, Amount.rubles(500));
        deposit.execute();
        account.withdraw(Amount.rubles(200));

        assertThatThrownBy(deposit::undo).isInstanceOf(IllegalStateException.class);
        assertThat(account.balance()).isEqualTo(30_000);
    }

    @Test
    void журнал_не_запоминает_упавшую_команду_и_сохраняет_команду_при_упавшей_отмене() {
        Account anna = Account.debit(new AccountId("40817-001"));
        Account boris = Account.debit(new AccountId("40817-002"));
        Ledger ledger = new Ledger();

        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);

        assertThatThrownBy(() -> ledger.run(new Withdraw(anna, Amount.rubles(100))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(ledger.size()).isZero();

        ledger.run(new Deposit(anna, Amount.rubles(500)));
        ledger.run(new Transfer(anna, boris, Amount.rubles(300)));
        assertThat(ledger.size()).isEqualTo(2);

        boris.withdraw(Amount.rubles(100));
        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);
        assertThat(ledger.size()).isEqualTo(2);
        assertThat(anna.balance()).isEqualTo(20_000);
        assertThat(boris.balance()).isEqualTo(20_000);

        boris.deposit(Amount.rubles(100));
        ledger.undoLast();
        assertThat(ledger.size()).isEqualTo(1);
        assertThat(anna.balance()).isEqualTo(50_000);
        assertThat(boris.balance()).isZero();

        ledger.undoLast();
        assertThat(ledger.size()).isZero();
        assertThat(anna.balance()).isZero();
    }
}
