package ru.csu.iit.master2026.oot.class06base.seams;

import java.util.List;

/**
 * Legacy: ночная рассылка счетов. Приём Физерса «Parameterize Constructor»: почта приходит
 * через конструктор. Старый конструктор без параметров остался и подставляет настоящую почту —
 * вызывающий код править не пришлось.
 */
public class BillingJob {

    private final Mail mail;

    public BillingJob() {
        this(new SmtpMail("smtp.shop.example", 25));
    }

    public BillingJob(Mail mail) {
        this.mail = mail;
    }

    /** Сколько счетов отправлено. Нулевые счета не отправляются. */
    public int run(List<Invoice> invoices) {
        int sent = 0;
        for (Invoice invoice : invoices) {
            if (invoice.rubles() > 0) {
                mail.send(invoice.email(), "Счёт " + invoice.number() + ": " + invoice.rubles() + " руб.");
                sent++;
            }
        }
        return sent;
    }
}
