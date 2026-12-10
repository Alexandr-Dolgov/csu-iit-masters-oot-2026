package ru.csu.iit.master2026.oot.class06base.seams;

/** Адаптер библиотеки к {@link Mail}. Соединение открывается при первом письме. */
public final class SmtpMail implements Mail {

    private final String host;
    private final int port;
    private SmtpClient smtp;

    public SmtpMail(String host, int port) {
        this.host = host;
        this.port = port;
    }

    @Override
    public void send(String to, String text) {
        if (smtp == null) {
            smtp = new SmtpClient(host, port);
        }
        smtp.send(to, text);
    }
}
