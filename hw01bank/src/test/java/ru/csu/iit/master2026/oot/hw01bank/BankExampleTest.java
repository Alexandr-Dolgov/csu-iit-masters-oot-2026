package ru.csu.iit.master2026.oot.hw01bank;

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
    void отрицательную_сумму_создать_нельзя() {
        assertThatThrownBy(() -> new Amount(-100))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void суммы_равны_по_значению() {
        assertThat(Amount.rubles(100))
                .isEqualTo(new Amount(10_000));

        assertThat(Amount.rubles(100).hashCode())
                .isEqualTo(new Amount(10_000).hashCode());
    }

    @Test
    void суммы_складываются_и_вычитаются() {
        var amount = Amount.rubles(500);

        assertThat(amount.plus(Amount.rubles(200)))
                .isEqualTo(Amount.rubles(700));

        assertThat(amount.minus(Amount.rubles(200)))
                .isEqualTo(Amount.rubles(300));

        assertThat(amount).isEqualTo(Amount.rubles(500));
    }

    @Test
    void результат_вычитания_не_может_быть_отрицательным() {
        assertThatThrownBy(() ->
                Amount.rubles(100).minus(Amount.rubles(200)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void кредитный_лимит_нельзя_превысить() {
        boris.withdraw(Amount.rubles(800));

        assertThatThrownBy(() -> boris.withdraw(Amount.rubles(300)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(boris.balance()).isEqualTo(-80_000);
        assertThat(boris.available()).isEqualTo(Amount.rubles(200));
    }

    @Test
    void счета_равны_по_идентификатору() {
        var other = Account.debit(new AccountId("40817-001"));

        anna.deposit(Amount.rubles(500));

        assertThat(anna).isEqualTo(other);
        assertThat(anna.hashCode()).isEqualTo(other.hashCode());
    }

    @Test
    void операции_отменяются_в_обратном_порядке() {
        ledger.run(new Deposit(anna, Amount.rubles(500)));
        ledger.run(new Withdraw(anna, Amount.rubles(200)));

        assertThat(anna.balance()).isEqualTo(30_000);
        assertThat(ledger.size()).isEqualTo(2);

        ledger.undoLast();

        assertThat(anna.balance()).isEqualTo(50_000);
        assertThat(ledger.size()).isEqualTo(1);

        ledger.undoLast();

        assertThat(anna.balance()).isZero();
        assertThat(ledger.size()).isZero();
    }

    @Test
    void неудачная_операция_не_попадает_в_журнал() {
        assertThatThrownBy(() ->
                ledger.run(new Withdraw(anna, Amount.rubles(100))))
                .isInstanceOf(IllegalStateException.class);

        assertThat(ledger.size()).isZero();
        assertThat(anna.balance()).isZero();
    }

    @Test
    void неудачная_отмена_сохраняет_команду_в_журнале() {
        ledger.run(new Deposit(anna, Amount.rubles(500)));

        anna.withdraw(Amount.rubles(400));

        assertThatThrownBy(ledger::undoLast)
                .isInstanceOf(IllegalStateException.class);

        assertThat(anna.balance()).isEqualTo(10_000);
        assertThat(ledger.size()).isEqualTo(1);
    }

    @Test
    void неудачный_перевод_не_меняет_балансы() {
        anna.deposit(Amount.rubles(100));

        assertThatThrownBy(() ->
                ledger.run(new Transfer(anna, boris, Amount.rubles(200))))
                .isInstanceOf(IllegalStateException.class);

        assertThat(anna.balance()).isEqualTo(10_000);
        assertThat(boris.balance()).isZero();
        assertThat(ledger.size()).isZero();
    }

    @Test
    void неудачная_отмена_перевода_не_меняет_балансы() {
        anna.deposit(Amount.rubles(500));

        ledger.run(new Transfer(anna, boris, Amount.rubles(200)));

        boris.withdraw(Amount.rubles(1100));

        assertThatThrownBy(ledger::undoLast)
                .isInstanceOf(IllegalStateException.class);

        assertThat(anna.balance()).isEqualTo(30_000);
        assertThat(boris.balance()).isEqualTo(-90_000);
        assertThat(ledger.size()).isEqualTo(1);
    }

    @Test
    void перевод_на_тот_же_счёт_запрещён() {
        assertThatThrownBy(() ->
                new Transfer(anna, anna, Amount.rubles(100)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void переполнение_при_переводе_не_меняет_балансы() {
        var receiver = Account.debit(new AccountId("40817-003"));

        anna.deposit(Amount.rubles(100));
        receiver.deposit(new Amount(Long.MAX_VALUE));

        assertThatThrownBy(() ->
                ledger.run(new Transfer(anna, receiver, Amount.rubles(50))))
                .isInstanceOf(ArithmeticException.class);

        assertThat(anna.balance()).isEqualTo(10_000);
        assertThat(receiver.balance()).isEqualTo(Long.MAX_VALUE);
        assertThat(ledger.size()).isZero();
    }
}
