package ru.csu.iit.master2026.oot.class06base.seams;

/**
 * Условно сторонняя библиотека почты: исходники не наши, править нельзя.
 * Конструктор сразу открывает соединение — в тесте сервера нет.
 */
public class SmtpClient {

    public SmtpClient(String host, int port) {
        throw new IllegalStateException("Нет соединения с " + host + ":" + port);
    }

    public void send(String to, String text) {
        // отправка по сети
    }
}
