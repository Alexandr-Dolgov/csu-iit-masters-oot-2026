package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;

public interface MoneyFormat {
    String format(Money money);
}
