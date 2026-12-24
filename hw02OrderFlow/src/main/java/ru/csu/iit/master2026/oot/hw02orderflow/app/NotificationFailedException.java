package ru.csu.iit.master2026.oot.hw02orderflow.app;

/**
 * Уведомление не доставлено, вызов можно повторить.
 * Часть контракта порта {@link Notifier}, поэтому класс лежит в {@code app}.
 */
public final class NotificationFailedException extends RuntimeException {

    public NotificationFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
