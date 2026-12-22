package ru.csu.iit.master2026.oot.hw02legacy;

/** Порт отправки писем. Шов для почты. */
public interface Mailer {

    void send(String to, String text);
}