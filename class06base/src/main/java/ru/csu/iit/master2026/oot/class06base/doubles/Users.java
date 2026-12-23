package ru.csu.iit.master2026.oot.class06base.doubles;

import java.util.Optional;

/** Пользователи магазина. В продакшене — таблица в базе. */
public interface Users {

    Optional<User> findByEmail(String email);

    void changePassword(String userId, String password);
}
