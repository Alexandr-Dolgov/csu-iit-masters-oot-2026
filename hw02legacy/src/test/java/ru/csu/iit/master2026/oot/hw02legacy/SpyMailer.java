package ru.csu.iit.master2026.oot.hw02legacy;

import java.util.ArrayList;
import java.util.List;

/** Шпион: ничего не отправляет, запоминает письма. Проверки делает тест после действия. */
final class SpyMailer implements Mailer {

    record Letter(String to, String text) {
    }

    private final List<Letter> sent = new ArrayList<>();

    @Override
    public void send(String to, String text) {
        sent.add(new Letter(to, text));
    }

    List<Letter> sent() {
        return List.copyOf(sent);
    }
}
