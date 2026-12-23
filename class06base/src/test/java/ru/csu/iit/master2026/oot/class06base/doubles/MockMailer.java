package ru.csu.iit.master2026.oot.class06base.doubles;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Мок: ожидания задаются до действия, проверяет их сам мок.
 * Неожиданное письмо — ошибка сразу, в момент вызова; недошедшее ожидаемое — в {@link #verify()}.
 */
class MockMailer implements Mailer {

    private final Deque<String> expected = new ArrayDeque<>();

    MockMailer expectLetter(String to, String subject) {
        expected.add(to + " / " + subject);
        return this;
    }

    @Override
    public void send(String to, String subject, String body) {
        String actual = to + " / " + subject;
        if (!actual.equals(expected.poll())) {
            throw new AssertionError("неожиданное письмо: " + actual);
        }
    }

    void verify() {
        if (!expected.isEmpty()) {
            throw new AssertionError("письма не отправлены: " + expected);
        }
    }
}
