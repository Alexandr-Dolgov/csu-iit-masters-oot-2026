
package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AmountTest {

    @Test
    void равенство_по_значению_и_копейки() {
        assertThat(Amount.rubles(12))
                .isEqualTo(new Amount(1200));

        assertThat(Amount.rubles(12).hashCode())
                .isEqualTo(new Amount(1200).hashCode());

        assertThat(new Amount(123405).toString())
                .isEqualTo("1234.05 руб.");

        assertThat(Amount.ZERO.toString())
                .isEqualTo("0.00 руб.");
    }

    @Test
    void операции_не_изменяют_исходную_сумму() {
        Amount amount = Amount.rubles(10);

        assertThat(amount.plus(Amount.rubles(5)))
                .isEqualTo(Amount.rubles(15));

        assertThat(amount.minus(Amount.rubles(5)))
                .isEqualTo(Amount.rubles(5));

        assertThat(amount)
                .isEqualTo(Amount.rubles(10));

        assertThat(amount.isAtLeast(Amount.rubles(10)))
                .isTrue();

        assertThat(amount.isAtLeast(Amount.rubles(11)))
                .isFalse();
    }

    @Test
    void отрицательная_сумма_запрещена() {
        assertThatThrownBy(() -> new Amount(-1))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> Amount.rubles(-1))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> Amount.ZERO.minus(new Amount(1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void переполнение_не_даёт_неправильную_сумму() {
        assertThatThrownBy(() -> Amount.rubles(Long.MAX_VALUE))
                .isInstanceOf(ArithmeticException.class);

        assertThatThrownBy(() ->
                new Amount(Long.MAX_VALUE).plus(new Amount(1)))
                .isInstanceOf(ArithmeticException.class);
    }
}

