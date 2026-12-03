package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BankExampleTest {

    private final Account anna = Account.debit(new AccountId("40817-001"));
    private final Account boris = Account.credit(new AccountId("40817-002"), Amount.rubles(1000));
    private final Ledger ledger = new Ledger();

    @Test
    void перевод_и_его_отмена() {
        ledger.run(new Deposit(anna, Amount.rubles(500)));
        ledger.run(new Transfer(anna, boris, Amount.rubles(200)));

        assertThat(anna.balance()).isEqualTo(30_000);
        assertThat(boris.balance()).isEqualTo(20_000);

        ledger.undoLast();

        assertThat(anna.balance()).isEqualTo(50_000);
        assertThat(boris.balance()).isZero();
    }

    @Test
    void дебетовый_счёт_не_уходит_в_минус() {
        assertThatThrownBy(() -> anna.withdraw(Amount.rubles(1)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(anna.balance()).isZero();
    }

    @Test
    void кредитный_счёт_уходит_в_минус_до_лимита() {
        boris.withdraw(Amount.rubles(1000));

        assertThat(boris.balance()).isEqualTo(-100_000);
        assertThat(boris.available()).isEqualTo(Amount.ZERO);
    }

    @Test
    void сумма_равна_по_копейкам_и_не_бывает_отрицательной() {
        assertThat(Amount.rubles(10)).isEqualTo(new Amount(1_000));
        assertThat(Amount.rubles(1).plus(Amount.rubles(2))).isEqualTo(Amount.rubles(3));
        assertThat(new Amount(123_405)).hasToString("1234.05 руб.");

        assertThatThrownBy(() -> new Amount(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Amount.rubles(1).minus(Amount.rubles(2)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void счета_равны_по_номеру() {
        Account same = Account.debit(anna.id());
        anna.deposit(Amount.rubles(10));

        assertThat(anna).isEqualTo(same);
        assertThat(anna.hashCode()).isEqualTo(same.hashCode());
    }

    @Test
    void ниже_лимита_баланс_не_меняется() {
        boris.withdraw(Amount.rubles(1000));

        assertThatThrownBy(() -> boris.withdraw(new Amount(1)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(boris.balance()).isEqualTo(-100_000);
    }

    @Test
    void перевод_на_тот_же_счёт_запрещён() {
        assertThatThrownBy(() -> new Transfer(anna, anna, Amount.rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(anna.balance()).isZero();
    }

    @Test
    void неудачный_перевод_не_трогает_счета() {
        assertThatThrownBy(() -> new Transfer(anna, boris, Amount.rubles(1)).execute())
                .isInstanceOf(IllegalStateException.class);
        assertThat(anna.balance()).isZero();
        assertThat(boris.balance()).isZero();
    }

    @Test
    void отмена_пополнения_без_денег_оставляет_команду() {
        ledger.run(new Deposit(anna, Amount.rubles(100)));
        anna.withdraw(Amount.rubles(100));

        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);
        assertThat(anna.balance()).isZero();
        assertThat(ledger.size()).isEqualTo(1);
    }

    @Test
    void упавшая_команда_не_попадает_в_журнал() {
        assertThatThrownBy(() -> ledger.run(new Withdraw(anna, Amount.rubles(1))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(ledger.size()).isZero();
        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);
    }
}
