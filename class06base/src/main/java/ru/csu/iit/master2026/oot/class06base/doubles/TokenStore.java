package ru.csu.iit.master2026.oot.class06base.doubles;

import java.util.Optional;

/** Одноразовые токены сброса пароля. В продакшене — таблица в базе со сроком жизни. */
public interface TokenStore {

    String issue(String userId);

    /** Чей это токен. Второй раз тот же токен не сработает. */
    Optional<String> redeem(String token);
}
