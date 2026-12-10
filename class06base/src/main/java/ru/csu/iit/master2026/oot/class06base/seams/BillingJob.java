package ru.csu.iit.master2026.oot.class06base.seams;

import java.util.List;

/** Legacy: ночная рассылка счетов. Писали без тестов; почтовый клиент создаётся прямо в методе. */
public class BillingJob {

    /** Сколько счетов отправлено. Нулевые счета не отправляются. */
    public int run(List<Invoice> invoices) {
        SmtpClient smtp = new SmtpClient("smtp.shop.example", 25);
        int sent = 0;
        for (Invoice invoice : invoices) {
            if (invoice.rubles() > 0) {
                smtp.send(invoice.email(), "Счёт " + invoice.number() + ": " + invoice.rubles() + " руб.");
                sent++;
            }
        }
        return sent;
    }
}
