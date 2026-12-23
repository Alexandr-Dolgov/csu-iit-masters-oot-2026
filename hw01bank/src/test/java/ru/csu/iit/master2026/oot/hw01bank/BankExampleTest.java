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

    // my tests

    @Test
    void нельзя_создать_отрицательную_сумму() {
        assertThatThrownBy(() -> new Amount(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void переполнение_сохраняет_деньги() {
        Amount oneKopeck = new Amount(1);
        new Deposit(anna, oneKopeck).execute();
        new Deposit(boris, new Amount(Long.MAX_VALUE)).execute();

        Transfer transfer = new Transfer(anna, boris, oneKopeck);

        assertThatThrownBy(transfer::execute)
                .isInstanceOf(IllegalStateException.class);
        assertThat(anna.balance()).isEqualTo(oneKopeck.kopecks());
        assertThat(boris.balance()).isEqualTo(Long.MAX_VALUE);
    }

    @Test
    void перевод_на_тот_же_номер_запрещёны() {
        Account anotherAnna = Account.debit(anna.id());

        assertThatThrownBy(() -> new Transfer(anna, anotherAnna, Amount.rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
