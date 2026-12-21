package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;

/** Формат суммы для текста уведомления. */
@FunctionalInterface
public interface MoneyFormat {

    String format(Money money);
}
