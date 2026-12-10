package ru.csu.iit.master2026.oot.class06base.seams;

import java.util.List;

/**
 * Legacy: ночная рассылка счетов. Приём Физерса «Subclass and Override Method»: отправка вынесена
 * в защищённый метод {@link #send}. Это объектный шов — тест подменяет поведение подклассом,
 * правила в {@link #run} не тронуты.
 */
public class BillingJob {

    private SmtpClient smtp;

    /** Сколько счетов отправлено. Нулевые счета не отправляются. */
    public int run(List<Invoice> invoices) {
        int sent = 0;
        for (Invoice invoice : invoices) {
            if (invoice.rubles() > 0) {
                send(invoice.email(), "Счёт " + invoice.number() + ": " + invoice.rubles() + " руб.");
                sent++;
            }
        }
        return sent;
    }

    /** Шов. Соединение открывается при первом письме. */
    protected void send(String to, String text) {
        if (smtp == null) {
            smtp = new SmtpClient("smtp.shop.example", 25);
        }
        smtp.send(to, text);
    }
}
