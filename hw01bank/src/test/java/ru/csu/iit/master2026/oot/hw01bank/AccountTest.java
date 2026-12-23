package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccountTest {

    @Test
    void пополнение_увеличивает_баланс() {
        Account account = Account.debit(new AccountId("D-1"));

        account.deposit(new Amount(100));
        account.deposit(new Amount(50));

        assertThat(account.balance()).isEqualTo(new Amount(150).kopecks());
    }

    @Test
    void кредитный_счёт_не_позволяет_снять_больше_остатка_лимита() {
        Account account = Account.credit(new AccountId("C-1"), new Amount(100));
        account.withdraw(new Amount(70));

        assertThat(account.available()).isEqualTo(new Amount(30));
        assertThatThrownBy(() -> account.withdraw(new Amount(31)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(account.balance()).isEqualTo(-70L);
    }

    @Test
    void счета_с_одинаковым_номером_равны_даже_при_разном_балансе() {
        Account first = Account.debit(new AccountId("A-1"));
        Account second = Account.debit(new AccountId("A-1"));

        first.deposit(new Amount(100));

        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
    }
}