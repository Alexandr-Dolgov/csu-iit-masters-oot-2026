package ru.csu.iit.master2026.oot.class06base.doubles;

/** Отправка писем. В продакшене — SMTP. */
public interface Mailer {

    void send(String to, String subject, String body);
}
