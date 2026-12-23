package ru.csu.iit.master2026.oot.class07base.hexagonal.adapter;

import ru.csu.iit.master2026.oot.class07base.hexagonal.core.SalesReport;

/** Ведущий адаптер: снаружи зовёт ядро. Веб, консоль, тест — ещё один такой же адаптер. */
public class ReportController {

    private final SalesReport report;

    public ReportController(SalesReport report) {
        this.report = report;
    }

    public String render() {
        long kopecks = report.revenue();
        return "Выручка: %d.%02d руб., лучший клиент: %s"
                .formatted(kopecks / 100, kopecks % 100, report.bestCustomer());
    }
}
