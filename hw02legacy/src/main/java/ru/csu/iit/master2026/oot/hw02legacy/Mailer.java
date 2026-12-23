package ru.csu.iit.master2026.oot.hw02legacy;

/** Почта. Шов для отправки писем. */
public interface Mailer {

    void send(String to, String text);
}
