package ru.csu.iit.master2026.oot.hw02legacy;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

public class ReturnReminder {

    private final Clock clock;
    private final RentalSource rentals;
    private final Mailer mailer;

    public ReturnReminder() {
        this(
                Clock.systemDefaultZone(),
                RentalDatabase.getInstance()::findActive,
                new SmtpMailer("smtp.rental.example", 25)::send
        );
    }

    public ReturnReminder(Clock clock, RentalSource rentals, Mailer mailer) {
        this.clock = clock;
        this.rentals = rentals;
        this.mailer = mailer;
    }

    public int run() {
        LocalDate today = LocalDate.now(clock);
        int sent = 0;

        for (Rental rental : rentals.findActive()) {
            long daysUntilDue = ChronoUnit.DAYS.between(today, rental.due());

            if (daysUntilDue == 1) {
                String text = "Завтра последний день: верните «"
                        + rental.item()
                        + "» до "
                        + rental.due().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
                        + ".";

                mailer.send(rental.email(), text);
                sent++;

            } else if (daysUntilDue == 0) {
                String text = "Сегодня последний день: верните «"
                        + rental.item()
                        + "».";

                mailer.send(rental.email(), text);
                sent++;

            } else if (daysUntilDue < 0) {
                long overdue = -daysUntilDue;

                long fine = Math.min(
                        rental.dailyFineKopecks() * overdue,
                        rental.depositKopecks()
                );

                String fineText = "%d.%02d руб.".formatted(
                        fine / 100,
                        fine % 100
                );

                String text = "Просрочка возврата «"
                        + rental.item()
                        + "» на "
                        + overdue
                        + " дн. Штраф: "
                        + fineText
                        + (fine == rental.depositKopecks()
                        ? " Залог удержан полностью."
                        : ".");

                mailer.send(rental.email(), text);
                sent++;
            }
        }

        return sent;
    }
}