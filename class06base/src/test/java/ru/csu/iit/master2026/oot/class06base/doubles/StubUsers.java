package ru.csu.iit.master2026.oot.class06base.doubles;

import java.util.Optional;

/** Заглушка: на вопрос — заготовленный ответ. Что с ней делали, не запоминает. */
class StubUsers implements Users {

    private final User user;

    StubUsers(User user) {
        this.user = user;
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return Optional.ofNullable(user).filter(u -> u.email().equals(email));
    }

    @Override
    public void changePassword(String userId, String password) {
    }
}
