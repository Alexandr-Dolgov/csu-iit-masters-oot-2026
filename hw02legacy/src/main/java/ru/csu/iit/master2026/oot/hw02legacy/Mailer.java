package ru.csu.iit.master2026.oot.hw02legacy;

/** Отправитель почтовых сообщений. */
public interface Mailer {
    void send(String to, String text);
}
