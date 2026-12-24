package ru.csu.iit.master2026.oot.hw02legacy;

/** Шов для отправки писем вместо прямого создания {@link SmtpMailer}. */
@FunctionalInterface
public interface Mailer {

    void send(String to, String text);
}
