package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BankTest {

    private final Account anna = Account.debit(new AccountId("anna"));
    private final Account boris = Account.credit(new AccountId("boris"), Amount.rubles(1000));
    private final Ledger ledger = new Ledger();

    @Test
    void amountHasValueEqualityAndIsImmutable() {
        Amount amount = new Amount(123405);
        assertThat(amount).isEqualTo(Amount.rubles(1234).plus(new Amount(5)))
                .hasSameHashCodeAs(new Amount(123405));
        assertThat(amount.toString()).isEqualTo("1234.05 руб.");
        assertThat(Amount.ZERO.toString()).isEqualTo("0.00 руб.");
        assertThat(amount.plus(new Amount(95))).isEqualTo(Amount.rubles(1235));
        assertThat(amount.minus(new Amount(5))).isEqualTo(Amount.rubles(1234));
        assertThat(amount.kopecks()).isEqualTo(123405);
        assertThat(amount.isAtLeast(new Amount(123405))).isTrue();
        assertThat(amount.isAtLeast(new Amount(123406))).isFalse();
    }

    @Test
    void negativeAmountsAndOverflowAreRejected() {
        assertThatThrownBy(() -> new Amount(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Amount.rubles(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Amount.ZERO.minus(new Amount(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Amount.rubles(Long.MAX_VALUE)).isInstanceOf(ArithmeticException.class);
        assertThatThrownBy(() -> new Amount(Long.MAX_VALUE).plus(new Amount(1)))
                .isInstanceOf(ArithmeticException.class);
    }

    @Test
    void accountEqualityDependsOnlyOnId() {
        Account sameId = Account.credit(new AccountId("anna"), Amount.rubles(10));
        Set<Account> accounts = new HashSet<>();
        accounts.add(anna);
        anna.deposit(Amount.rubles(500));
        assertThat(anna.id()).isEqualTo(new AccountId("anna"));
        assertThat(anna).isEqualTo(sameId).hasSameHashCodeAs(sameId).isNotEqualTo(boris);
        assertThat(accounts).contains(sameId);
    }

    @Test
    void debitCanWithdrawExactlyItsBalance() {
        anna.deposit(Amount.rubles(500));
        assertThat(anna.available()).isEqualTo(Amount.rubles(500));
        anna.withdraw(Amount.rubles(500));
        assertThat(anna.balance()).isZero();
        assertThatThrownBy(() -> anna.withdraw(new Amount(1))).isInstanceOf(IllegalStateException.class);
        assertThat(anna.balance()).isZero();
    }

    @Test
    void creditLimitIsRespectedAfterDepositsAndWithdrawals() {
        boris.deposit(Amount.rubles(200));
        assertThat(boris.available()).isEqualTo(Amount.rubles(1200));
        boris.withdraw(Amount.rubles(1200));
        assertThat(boris.balance()).isEqualTo(-100000);
        assertThat(boris.available()).isEqualTo(Amount.ZERO);
        assertThatThrownBy(() -> boris.withdraw(new Amount(1))).isInstanceOf(IllegalStateException.class);
        assertThat(boris.balance()).isEqualTo(-100000);
        boris.deposit(Amount.rubles(300));
        assertThat(boris.available()).isEqualTo(Amount.rubles(300));
    }

    @Test
    void zeroLimitAndZeroOperationsAreValid() {
        Account account = Account.credit(new AccountId("zero"), Amount.ZERO);
        account.deposit(Amount.ZERO);
        account.withdraw(Amount.ZERO);
        assertThat(account.balance()).isZero();
        assertThatThrownBy(() -> account.withdraw(new Amount(1))).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void depositsCannotOverflowOrCorruptAvailability() {
        anna.deposit(new Amount(Long.MAX_VALUE));
        assertThatThrownBy(() -> anna.deposit(new Amount(1))).isInstanceOf(ArithmeticException.class);
        assertThat(anna.balance()).isEqualTo(Long.MAX_VALUE);
        assertThatThrownBy(() -> boris.deposit(new Amount(Long.MAX_VALUE)))
                .isInstanceOf(ArithmeticException.class);
        assertThat(boris.balance()).isZero();
        assertThat(boris.available()).isEqualTo(Amount.rubles(1000));
    }

    @Test
    void depositAndWithdrawCanBeUndoneInReverseOrder() {
        ledger.run(new Deposit(anna, Amount.rubles(500)));
        ledger.run(new Withdraw(anna, Amount.rubles(200)));
        assertThat(anna.balance()).isEqualTo(30000);
        assertThat(ledger.size()).isEqualTo(2);
        ledger.undoLast();
        assertThat(anna.balance()).isEqualTo(50000);
        ledger.undoLast();
        assertThat(anna.balance()).isZero();
        assertThat(ledger.size()).isZero();
    }

    @Test
    void failedExecutionDoesNotEnterLedger() {
        ledger.run(new Deposit(anna, Amount.rubles(10)));
        assertThatThrownBy(() -> ledger.run(new Withdraw(anna, Amount.rubles(11))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(ledger.size()).isEqualTo(1);
        assertThat(anna.balance()).isEqualTo(1000);
        ledger.undoLast();
        assertThat(anna.balance()).isZero();
    }

    @Test
    void failedDepositUndoStaysInLedgerAndCanBeRetried() {
        ledger.run(new Deposit(anna, Amount.rubles(500)));
        anna.withdraw(Amount.rubles(500));
        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);
        assertThat(anna.balance()).isZero();
        assertThat(ledger.size()).isEqualTo(1);
        anna.deposit(Amount.rubles(500));
        ledger.undoLast();
        assertThat(anna.balance()).isZero();
        assertThat(ledger.size()).isZero();
    }

    @Test
    void emptyLedgerCannotBeUndone() {
        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);
        assertThat(ledger.size()).isZero();
    }

    @Test
    void transferCanUseCreditAndUndoRestoresBothAccounts() {
        ledger.run(new Transfer(boris, anna, Amount.rubles(1000)));
        assertThat(boris.balance()).isEqualTo(-100000);
        assertThat(anna.balance()).isEqualTo(100000);
        ledger.undoLast();
        assertThat(anna.balance()).isZero();
        assertThat(boris.balance()).isZero();
    }

    @Test
    void insufficientFundsLeaveBothAccountsUnchanged() {
        anna.deposit(Amount.rubles(50));
        assertThatThrownBy(() -> ledger.run(new Transfer(anna, boris, Amount.rubles(51))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(anna.balance()).isEqualTo(5000);
        assertThat(boris.balance()).isZero();
        assertThat(ledger.size()).isZero();
    }

    @Test
    void failedTransferUndoChangesNeitherAccountAndStaysInLedger() {
        Account target = Account.debit(new AccountId("target"));
        anna.deposit(Amount.rubles(500));
        ledger.run(new Transfer(anna, target, Amount.rubles(200)));
        target.withdraw(Amount.rubles(200));
        assertThatThrownBy(ledger::undoLast).isInstanceOf(IllegalStateException.class);
        assertThat(anna.balance()).isEqualTo(30000);
        assertThat(target.balance()).isZero();
        assertThat(ledger.size()).isEqualTo(1);
        target.deposit(Amount.rubles(200));
        ledger.undoLast();
        assertThat(anna.balance()).isEqualTo(50000);
        assertThat(target.balance()).isZero();
        assertThat(ledger.size()).isZero();
    }

    @Test
    void targetOverflowDoesNotDebitSource() {
        anna.deposit(new Amount(Long.MAX_VALUE));
        boris.deposit(new Amount(1));
        assertThatThrownBy(() -> new Transfer(boris, anna, new Amount(1)).execute())
                .isInstanceOf(ArithmeticException.class);
        assertThat(anna.balance()).isEqualTo(Long.MAX_VALUE);
        assertThat(boris.balance()).isEqualTo(1);
    }

    @Test
    void overflowDuringUndoChangesNeitherAccount() {
        Account target = Account.debit(new AccountId("target"));
        anna.deposit(new Amount(Long.MAX_VALUE));
        ledger.run(new Transfer(anna, target, new Amount(1)));
        anna.deposit(new Amount(1));
        assertThatThrownBy(ledger::undoLast).isInstanceOf(ArithmeticException.class);
        assertThat(anna.balance()).isEqualTo(Long.MAX_VALUE);
        assertThat(target.balance()).isEqualTo(1);
        assertThat(ledger.size()).isEqualTo(1);
    }

    @Test
    void transferToSameEntityIsRejectedInConstructor() {
        assertThatThrownBy(() -> new Transfer(anna, anna, Amount.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        Account sameId = Account.debit(new AccountId("anna"));
        assertThatThrownBy(() -> new Transfer(anna, sameId, Amount.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void commandsRejectRepeatedExecutionAndUndoBeforeExecution() {
        Command[] commands = {
                new Deposit(anna, Amount.ZERO),
                new Withdraw(anna, Amount.ZERO),
                new Transfer(anna, boris, Amount.ZERO)
        };
        for (Command command : commands) {
            assertThatThrownBy(command::undo).isInstanceOf(IllegalStateException.class);
            command.execute();
            assertThatThrownBy(command::execute).isInstanceOf(IllegalStateException.class);
            command.undo();
            assertThatThrownBy(command::undo).isInstanceOf(IllegalStateException.class);
            command.execute();
            command.undo();
        }
        assertThat(anna.balance()).isZero();
        assertThat(boris.balance()).isZero();
    }
}
