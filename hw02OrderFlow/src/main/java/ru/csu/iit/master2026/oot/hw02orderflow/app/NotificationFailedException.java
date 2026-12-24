package ru.csu.iit.master2026.oot.hw02orderflow.app;

/** Уведомление не доставлено, его можно повторить. Часть контракта порта Notifier. */
public class NotificationFailedException extends RuntimeException {

    public NotificationFailedException(String message, Throwable cause) {
        super(message, cause);
    }

    public NotificationFailedException(String message) {
        super(message);
    }
}