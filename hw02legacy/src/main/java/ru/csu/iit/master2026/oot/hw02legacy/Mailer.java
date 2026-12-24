package ru.csu.iit.master2026.oot.hw02legacy;

/** Куда уходит письмо клиенту. */
public interface Mailer {

    void send(String to, String text);
}
