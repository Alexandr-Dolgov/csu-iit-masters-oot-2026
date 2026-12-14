package ru.csu.iit.master2026.oot.class06base.doubles;

import java.util.ArrayList;
import java.util.List;

/** Шпион: ничего не отправляет, запоминает письма. Что проверить, решает тест — после действия. */
class SpyMailer implements Mailer {

    record Letter(String to, String subject, String body) {
    }

    final List<Letter> sent = new ArrayList<>();

    @Override
    public void send(String to, String subject, String body) {
        sent.add(new Letter(to, subject, body));
    }
}
