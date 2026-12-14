package ru.csu.iit.master2026.oot.class06base.doubles;

import java.util.Optional;

/**
 * Сброс пароля: письмо со ссылкой, затем новый пароль по токену из ссылки.
 * Четыре зависимости — база, хранилище токенов, почта, журнал. В тесте ни одной настоящей не будет.
 */
public final class PasswordReset {

    private final Users users;
    private final TokenStore tokens;
    private final Mailer mailer;
    private final AuditLog audit;

    public PasswordReset(Users users, TokenStore tokens, Mailer mailer, AuditLog audit) {
        this.users = users;
        this.tokens = tokens;
        this.mailer = mailer;
        this.audit = audit;
    }

    /** Неизвестный адрес — молча ничего: не подсказываем, зарегистрирован ли человек. */
    public void requestReset(String email) {
        Optional<User> user = users.findByEmail(email);
        if (user.isEmpty()) {
            return;
        }
        String token = tokens.issue(user.get().id());
        mailer.send(email, "Сброс пароля", "https://shop.example/reset?token=" + token);
    }

    public boolean confirm(String token, String newPassword) {
        Optional<String> userId = tokens.redeem(token);
        if (userId.isEmpty()) {
            return false;
        }
        users.changePassword(userId.get(), newPassword);
        audit.record("пароль изменён: " + userId.get());
        return true;
    }
}
