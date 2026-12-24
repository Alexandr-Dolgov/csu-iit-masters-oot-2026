package ru.csu.iit.master2026.oot.hw02orderflow.app;

public class NotificationFailedException extends RuntimeException{

    // Исключение, если уведомление не доставлено (с описанием ошибки и причины её возникновения)
    public NotificationFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
