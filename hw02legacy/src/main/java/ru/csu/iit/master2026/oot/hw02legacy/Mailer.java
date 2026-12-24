package ru.csu.iit.master2026.oot.hw02legacy;

/** Шов для почты: куда отправлять письма. */
public interface Mailer {

    void send(String to, String text);
}