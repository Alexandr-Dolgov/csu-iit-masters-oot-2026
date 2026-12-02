
package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccountTest {

    @Test
    void равенство_по_номеру_не_зависит_от_баланса_и_типа() {
        Account a = Account.debit(new AccountId("A"));

        Account b = Account.credit(
                new AccountId("A"),
                Amount.rubles(100)
        );

        a.deposit(Amount.rubles(50));

        assertThat(a).isEqualTo(b);

        assertThat(a.hashCode())
                .isEqualTo(b.hashCode());

        assertThat(a)
                .isNotEqualTo(Account.debit(new AccountId("B")));

        assertThat(a.id())
                .isEqualTo(new AccountId("A"));
    }

    @Test
    void дебетовый_счёт_позволяет_снять_ровно_баланс() {
        Account a = Account.debit(new AccountId("A"));

        a.deposit(new Amount(350));

        assertThat(a.available())
                .isEqualTo(new Amount(350));

        assertThatThrownBy(() -> a.withdraw(new Amount(351)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(a.balance()).isEqualTo(350);

        a.withdraw(new Amount(350));

        assertThat(a.balance()).isZero();
    }

    @Test
    void кредитный_лимит_и_погашение_долга() {
        Account a = Account.credit(
                new AccountId("A"),
                Amount.rubles(100)
        );

        assertThat(a.available())
                .isEqualTo(Amount.rubles(100));

        a.withdraw(Amount.rubles(100));

        assertThatThrownBy(() -> a.withdraw(new Amount(1)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(a.balance()).isEqualTo(-10000);

        a.deposit(Amount.rubles(30));

        assertThat(a.balance()).isEqualTo(-7000);

        assertThat(a.available())
                .isEqualTo(Amount.rubles(30));
    }
}
