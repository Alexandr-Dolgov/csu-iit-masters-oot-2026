package ru.csu.iit.master2026.oot.hw02orderflow.app;

/** Уведомление не доставлено; отправку можно повторить. */
public final class NotificationFailedException extends RuntimeException {

    public NotificationFailedException(String message) {
        super(message);
    }

    public NotificationFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}