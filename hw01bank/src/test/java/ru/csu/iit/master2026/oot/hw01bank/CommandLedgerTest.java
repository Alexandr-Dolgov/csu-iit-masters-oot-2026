
package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw01bank.Amount.rubles;

class CommandLedgerTest {

    private final Account a =
            Account.debit(new AccountId("A"));

    private final Account b =
            Account.debit(new AccountId("B"));

    private final Ledger ledger = new Ledger();

    @Test
    void журнал_отменяет_в_обратном_порядке() {
        ledger.run(new Deposit(a, rubles(100)));
        ledger.run(new Withdraw(a, rubles(30)));

        assertThat(ledger.size()).isEqualTo(2);

        ledger.undoLast();

        assertThat(a.balance()).isEqualTo(10000);
        assertThat(ledger.size()).isEqualTo(1);

        ledger.undoLast();

        assertThat(a.balance()).isZero();
        assertThat(ledger.size()).isZero();

        assertThatThrownBy(ledger::undoLast)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void неудачное_выполнение_не_попадает_в_журнал() {
        assertThatThrownBy(() ->
                ledger.run(new Withdraw(a, rubles(1))))
                .isInstanceOf(IllegalStateException.class);

        assertThat(a.balance()).isZero();
        assertThat(ledger.size()).isZero();
    }

    @Test
    void неудачная_отмена_пополнения_оставляет_команду_в_журнале() {
        ledger.run(new Deposit(a, rubles(100)));

        a.withdraw(rubles(90));

        assertThatThrownBy(ledger::undoLast)
                .isInstanceOf(IllegalStateException.class);

        assertThat(a.balance()).isEqualTo(1000);
        assertThat(ledger.size()).isEqualTo(1);

        a.deposit(rubles(90));

        ledger.undoLast();

        assertThat(a.balance()).isZero();
        assertThat(ledger.size()).isZero();
    }

    @Test
    void перевод_при_недостатке_средств_атомарен() {
        a.deposit(rubles(10));
        b.deposit(rubles(20));

        assertThatThrownBy(() ->
                ledger.run(new Transfer(a, b, rubles(11))))
                .isInstanceOf(IllegalStateException.class);

        assertThat(a.balance()).isEqualTo(1000);
        assertThat(b.balance()).isEqualTo(2000);
        assertThat(ledger.size()).isZero();
    }

    @Test
    void неудачная_отмена_перевода_атомарна_и_может_быть_повторена() {
        a.deposit(rubles(100));

        ledger.run(new Transfer(a, b, rubles(40)));

        b.withdraw(rubles(30));

        assertThatThrownBy(ledger::undoLast)
                .isInstanceOf(IllegalStateException.class);

        assertThat(a.balance()).isEqualTo(6000);
        assertThat(b.balance()).isEqualTo(1000);
        assertThat(ledger.size()).isEqualTo(1);

        b.deposit(rubles(30));

        ledger.undoLast();

        assertThat(a.balance()).isEqualTo(10000);
        assertThat(b.balance()).isZero();
        assertThat(ledger.size()).isZero();
    }

    @Test
    void перевод_на_тот_же_номер_запрещён() {
        assertThatThrownBy(() ->
                new Transfer(a, a, rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);

        Account sameId = Account.credit(
                new AccountId("A"),
                rubles(100)
        );

        assertThatThrownBy(() ->
                new Transfer(a, sameId, rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void переполнение_счёта_получателя_не_списывает_деньги() {
        a.deposit(new Amount(1));
        b.deposit(new Amount(Long.MAX_VALUE));

        assertThatThrownBy(() ->
                ledger.run(new Transfer(a, b, new Amount(1))))
                .isInstanceOf(IllegalStateException.class);

        assertThat(a.balance()).isEqualTo(1);
        assertThat(b.balance()).isEqualTo(Long.MAX_VALUE);
        assertThat(ledger.size()).isZero();
    }

    @Test
    void переполнение_при_отмене_перевода_не_меняет_счета() {
        a.deposit(new Amount(1));

        ledger.run(new Transfer(a, b, new Amount(1)));

        a.deposit(new Amount(Long.MAX_VALUE));

        assertThatThrownBy(ledger::undoLast)
                .isInstanceOf(IllegalStateException.class);

        assertThat(a.balance()).isEqualTo(Long.MAX_VALUE);
        assertThat(b.balance()).isEqualTo(1);
        assertThat(ledger.size()).isEqualTo(1);
    }
}
