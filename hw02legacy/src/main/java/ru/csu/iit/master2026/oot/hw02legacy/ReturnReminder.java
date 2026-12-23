package ru.csu.iit.master2026.oot.hw02legacy;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Напоминания о возврате вещей, взятых напрокат. Планировщик запускает {@link #run()} раз в день.
 *
 * <p>Для каждой невозвращённой вещи, по сроку возврата {@code due} и сегодняшней дате:
 * <ul>
 *   <li>срок завтра — письмо {@code Завтра последний день: верните «Палатка» до 15.12.2026.};</li>
 *   <li>срок сегодня — {@code Сегодня последний день: верните «Палатка».};</li>
 *   <li>просрочка N дней — штраф N × дневной штраф, но не больше залога:
 *       {@code Просрочка 3 дн. по «Палатка»: штраф 450.00 руб.}; если штраф дошёл до залога, в конце
 *       добавляется {@code  Залог удержан полностью.};</li>
 *   <li>до срока больше дня — письма нет.</li>
 * </ul>
 * Письмо уходит на {@code email} вещи. Возвращает, сколько писем отправлено.
 * Если отправка упала, исключение летит дальше: остальные письма в этот запуск не уходят.
 */
public class ReturnReminder {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final Clock clock;
    private final RentalSource rentals;
    private final Supplier<Mailer> mailerFactory;

    public ReturnReminder() {
        this(Clock.systemDefaultZone(), () -> RentalDatabase.getInstance().findActive(),
                () -> new SmtpMailer("smtp.rental.example", 25)::send);
    }

    public ReturnReminder(Clock clock, RentalSource rentals, Mailer mailer) {
        this(clock, rentals, () -> mailer);
    }

    private ReturnReminder(Clock clock, RentalSource rentals, Supplier<Mailer> mailerFactory) {
        this.clock = clock;
        this.rentals = rentals;
        this.mailerFactory = mailerFactory;
    }

    public int run() {
        LocalDate today = LocalDate.now(clock);
        Mailer mailer = mailerFactory.get();
        int sent = 0;
        for (Rental rental : rentals.findActive()) {
            Optional<String> text = reminderText(rental, today);
            if (text.isPresent()) {
                mailer.send(rental.email(), text.get());
                sent++;
            }
        }
        return sent;
    }

    private static Optional<String> reminderText(Rental rental, LocalDate today) {
        long overdue = ChronoUnit.DAYS.between(rental.due(), today);
        if (overdue < -1) {
            return Optional.empty();
        }
        if (overdue == -1) {
            return Optional.of("Завтра последний день: верните «" + rental.item()
                    + "» до " + rental.due().format(DATE) + ".");
        }
        if (overdue == 0) {
            return Optional.of("Сегодня последний день: верните «" + rental.item() + "».");
        }
        return Optional.of(overdueText(rental, overdue));
    }

    private static String overdueText(Rental rental, long overdue) {
        long fine = Math.min(rental.dailyFineKopecks() * overdue, rental.depositKopecks());
        String text = "Просрочка " + overdue + " дн. по «" + rental.item() + "»: штраф " + formatFine(fine);
        return fine == rental.depositKopecks() ? text + " Залог удержан полностью." : text;
    }

    private static String formatFine(long kopecks) {
        return "%d.%02d руб.".formatted(kopecks / 100, kopecks % 100);
    }
}
