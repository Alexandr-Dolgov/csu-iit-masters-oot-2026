package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BankOperationsTest {

    @Test
    void comparesAndFormatsAmountsByValue() {
        Amount amount = new Amount(123_405);

        assertThat(amount.plus(new Amount(95))).isEqualTo(Amount.rubles(1235));
        assertThat(amount.minus(new Amount(5))).isEqualTo(Amount.rubles(1234));
        assertThat(amount.isAtLeast(new Amount(123_405))).isTrue();
        assertThat(amount.hashCode()).isEqualTo(new Amount(123_405).hashCode());
        assertThat(amount.toString()).isEqualTo("1234.05 руб.");
        assertThatThrownBy(() -> new Amount(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Amount.ZERO.minus(amount)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void comparesAccountsById() {
        Account debit = Account.debit(new AccountId("1"));
        Account credit = Account.credit(new AccountId("1"), Amount.rubles(10));
        debit.deposit(Amount.rubles(1));

        assertThat(debit).isEqualTo(credit);
        assertThat(debit.hashCode()).isEqualTo(credit.hashCode());
        assertThatThrownBy(() -> new Transfer(debit, credit, Amount.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void undoesWithdrawalAndDepositInReverseOrder() {
        Account account = Account.debit(new AccountId("1"));
        Ledger ledger = new Ledger();
        ledger.run(new Deposit(account, Amount.rubles(10)));
        ledger.run(new Withdraw(account, Amount.rubles(7)));

        ledger.undoLast();
        assertThat(account.balance()).isEqualTo(1000);
        assertThat(ledger.size()).isEqualTo(1);

        ledger.undoLast();
        assertThat(account.balance()).isZero();
        assertThat(ledger.size()).isZero();
        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void keepsBalancesAndLedgerWhenTransferFails() {
        Account from = Account.debit(new AccountId("1"));
        Account to = Account.debit(new AccountId("2"));
        Ledger ledger = new Ledger();
        from.deposit(new Amount(1));
        to.deposit(new Amount(Long.MAX_VALUE));

        assertThatThrownBy(() -> ledger.run(new Transfer(from, to, new Amount(1))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(from.balance()).isEqualTo(1);
        assertThat(to.balance()).isEqualTo(Long.MAX_VALUE);
        assertThat(ledger.size()).isZero();
    }

    @Test
    void keepsBalancesAndEntryWhenTransferUndoFails() {
        Account from = Account.debit(new AccountId("1"));
        Account to = Account.debit(new AccountId("2"));
        Ledger ledger = new Ledger();
        from.deposit(Amount.rubles(10));
        ledger.run(new Transfer(from, to, Amount.rubles(7)));
        to.withdraw(Amount.rubles(5));

        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);
        assertThat(from.balance()).isEqualTo(300);
        assertThat(to.balance()).isEqualTo(200);
        assertThat(ledger.size()).isEqualTo(1);

        to.deposit(Amount.rubles(5));
        ledger.undoLast();
        assertThat(from.balance()).isEqualTo(1000);
        assertThat(to.balance()).isZero();
        assertThat(ledger.size()).isZero();
    }

    @Test
    void keepsBalanceAndEntryWhenDepositUndoFails() {
        Account account = Account.debit(new AccountId("1"));
        Ledger ledger = new Ledger();
        ledger.run(new Deposit(account, Amount.rubles(10)));
        account.withdraw(Amount.rubles(7));

        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);
        assertThat(account.balance()).isEqualTo(300);
        assertThat(ledger.size()).isEqualTo(1);
    }

    @Test
    void rejectsUndoOfSpentDepositOnCreditAccount() {
        Account account = Account.credit(new AccountId("1"), Amount.rubles(100));
        Ledger ledger = new Ledger();
        ledger.run(new Deposit(account, Amount.rubles(10)));
        account.withdraw(Amount.rubles(10));

        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);
        assertThat(account.balance()).isZero();
        assertThat(ledger.size()).isEqualTo(1);
    }

    @Test
    void allowsDepositUndoToRestorePreviousDebt() {
        Account account = Account.credit(new AccountId("1"), Amount.rubles(100));
        account.withdraw(Amount.rubles(15));
        Ledger ledger = new Ledger();
        Deposit deposit = new Deposit(account, Amount.rubles(10));
        ledger.run(deposit);
        ledger.run(deposit);

        ledger.undoLast();
        assertThat(account.balance()).isEqualTo(-500);
        ledger.undoLast();
        assertThat(account.balance()).isEqualTo(-1500);
    }
}
