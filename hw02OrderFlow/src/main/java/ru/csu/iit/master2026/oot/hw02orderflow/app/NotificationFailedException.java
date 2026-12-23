package ru.csu.iit.master2026.oot.hw02orderflow.app;

/**
 * Уведомление не доставлено, его можно повторить. Часть контракта порта {@link Notifier}:
 * сценарии и обёртки знают этот сбой и не знают исключений конкретного шлюза.
 */
public class NotificationFailedException extends RuntimeException {

    public NotificationFailedException(String message) {
        super(message);
    }

    public NotificationFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
