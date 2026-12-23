package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CommandTest {

    private final Account debit = Account.debit(new AccountId("D-1"));
    private final Account credit = Account.credit(new AccountId("C-1"), Amount.rubles(1000));

    @Test
    void отмена_пополнения_не_использует_кредитный_лимит() {
        Amount amount = Amount.rubles(100);
        Deposit deposit = new Deposit(credit, amount);
        deposit.execute();

        new Withdraw(credit, amount).execute();

        assertThatThrownBy(deposit::undo)
                .isInstanceOf(IllegalStateException.class);

        assertThat(credit.balance()).isZero();
    }

    @Test
    void нулевое_пополнение_можно_отменить_при_отрицательном_балансе() {
        new Withdraw(credit, Amount.rubles(100)).execute();
        long balanceBefore = credit.balance();
        Deposit deposit = new Deposit(credit, Amount.ZERO);

        deposit.execute();
        deposit.undo();

        assertThat(credit.balance()).isEqualTo(balanceBefore);
    }

    @Test
    void отмена_снятия_возвращает_только_снятую_сумму() {
        new Deposit(debit, Amount.rubles(100)).execute();

        Withdraw withdraw = new Withdraw(debit, Amount.rubles(30));
        withdraw.execute();
        assertThat(debit.balance()).isEqualTo(Amount.rubles(70).kopecks());

        new Deposit(debit, Amount.rubles(5)).execute();
        withdraw.undo();

        assertThat(debit.balance()).isEqualTo(Amount.rubles(105).kopecks());
    }

    @Test
    void неудачная_отмена_перевода_сохраняет_балансы_обоих_счетов() {
        Amount amount = Amount.rubles(100);
        Transfer transfer = new Transfer(credit, debit, amount);
        transfer.execute();
        new Withdraw(debit, Amount.rubles(1)).execute();

        assertThatThrownBy(transfer::undo)
                .isInstanceOf(IllegalStateException.class);

        assertThat(credit.balance()).isEqualTo(-Amount.rubles(100).kopecks());
        assertThat(debit.balance()).isEqualTo(Amount.rubles(99).kopecks());
    }
}