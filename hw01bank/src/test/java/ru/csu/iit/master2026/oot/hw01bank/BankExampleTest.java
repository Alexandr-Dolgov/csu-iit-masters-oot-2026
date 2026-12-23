package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Примеры, с которых можно начать. Уберите {@code @Disabled}, когда появится реализация, и допишите свои тесты. */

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
    void сумма_не_может_быть_отрицательной() {
        assertThatThrownBy(() -> new Amount(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void вычитание_сумм_не_уходит_в_минус() {
        Amount ten = Amount.rubles(10);
        Amount five = Amount.rubles(5);

        assertThat(ten.minus(five)).isEqualTo(five);
        assertThatThrownBy(() -> five.minus(ten))
                .isInstanceOf(IllegalArgumentException.class);
    }


    @Test
    void перевод_на_тот_же_счет_запрещен() {
        assertThatThrownBy(() -> new Transfer(anna, anna, Amount.rubles(10)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void атомарность_перевода_при_нехватке_средств() {
        anna.deposit(Amount.rubles(50));


        assertThatThrownBy(() -> ledger.run(new Transfer(anna, boris, Amount.rubles(100))))
                .isInstanceOf(IllegalStateException.class);


        assertThat(anna.balance()).isEqualTo(50_00);
        assertThat(boris.balance()).isZero();


        assertThat(ledger.size()).isZero();
    }

    @Test
    void отмена_перевода_если_деньги_уже_потрачены() {
        Account vanya = Account.debit(new AccountId("40817-003"));

        anna.deposit(Amount.rubles(100));
        ledger.run(new Transfer(anna, vanya, Amount.rubles(100)));

        // Ваня тратит все полученные деньги
        vanya.withdraw(Amount.rubles(100));

        // Пытаемся отменить перевод. У Вани 0 на счете, снять с него 100 не получится (нет лимита).
        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);

        // Балансы не изменились от попытки отмены
        assertThat(anna.balance()).isZero();
        assertThat(vanya.balance()).isZero();

        // Команда осталась в журнале (отмена не удалась)
        assertThat(ledger.size()).isEqualTo(1);
    }

    @Test
    void отмена_пополнения_если_денег_уже_нет() {
        ledger.run(new Deposit(anna, Amount.rubles(100)));


        anna.withdraw(Amount.rubles(100));


        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);

        assertThat(anna.balance()).isZero();


        assertThat(ledger.size()).isEqualTo(1);
    }



    @Test
    void нельзя_отменить_пустой_журнал() {
        assertThatThrownBy(ledger::undoLast)
                .isInstanceOf(IllegalStateException.class);
    }
}
