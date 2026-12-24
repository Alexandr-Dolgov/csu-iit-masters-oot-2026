package ru.csu.iit.master2026.oot.hw02legacy;

/** Порт: отправка писем. */
public interface Mailer {
    void send(String to, String text);
}