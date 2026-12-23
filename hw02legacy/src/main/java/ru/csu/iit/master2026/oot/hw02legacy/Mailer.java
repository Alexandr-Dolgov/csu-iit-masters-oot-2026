package ru.csu.iit.master2026.oot.hw02legacy;

/** Кто отправляет письма. Шов: в тесте вместо SMTP — двойник. */
public interface Mailer {

    void send(String to, String text);
}
