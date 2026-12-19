package ru.csu.iit.master2026.oot.hw02legacy;

/** Отправка напоминания клиенту. */
public interface Mailer {

    void send(String to, String text);
}
