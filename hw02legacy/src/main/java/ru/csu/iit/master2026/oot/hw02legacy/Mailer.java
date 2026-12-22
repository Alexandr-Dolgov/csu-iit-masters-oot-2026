package ru.csu.iit.master2026.oot.hw02legacy;

/**
 * Шов для отправки писем.
 *
 * <p>В продакшене — {@link SmtpMailer}, в тестах — шпион или мок.
 */
public interface Mailer {

    void send(String to, String text);
}
