package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LedgerTest {

    private final Account account = Account.debit(new AccountId("D-1"));
    private final Ledger ledger = new Ledger();

    @Test
    void неудачная_команда_не_попадает_в_историю() {
        ledger.run(new Deposit(account, Amount.rubles(100)));

        assertThatThrownBy(() ->
                ledger.run(new Withdraw(account, Amount.rubles(101))))
                .isInstanceOf(IllegalStateException.class);

        assertThat(ledger.size()).isEqualTo(1);
        assertThat(account.balance()).isEqualTo(Amount.rubles(100).kopecks());

        ledger.undoLast();

        assertThat(ledger.size()).isZero();
        assertThat(account.balance()).isZero();
    }

    @Test
    void после_неудачной_отмены_ту_же_команду_можно_отменить_повторно() {
        Amount amount = Amount.rubles(100);
        ledger.run(new Deposit(account, amount));
        new Withdraw(account, amount).execute();

        assertThatThrownBy(ledger::undoLast)
                .isInstanceOf(IllegalStateException.class);

        assertThat(ledger.size()).isEqualTo(1);
        assertThat(account.balance()).isZero();

        new Deposit(account, amount).execute();
        ledger.undoLast();

        assertThat(ledger.size()).isZero();
        assertThat(account.balance()).isZero();
    }

    @Test
    void журнал_отменяет_операции_в_обратном_порядке() {
        ledger.run(new Deposit(account, Amount.rubles(100)));
        ledger.run(new Withdraw(account, Amount.rubles(30)));

        assertThat(account.balance()).isEqualTo(Amount.rubles(70).kopecks());
        assertThat(ledger.size()).isEqualTo(2);

        ledger.undoLast();

        assertThat(account.balance()).isEqualTo(Amount.rubles(100).kopecks());
        assertThat(ledger.size()).isEqualTo(1);

        ledger.undoLast();

        assertThat(account.balance()).isZero();
        assertThat(ledger.size()).isZero();
        assertThatThrownBy(ledger::undoLast)
                .isInstanceOf(IllegalStateException.class);
    }
}