package ru.csu.iit.master2026.oot.class07base.layers.web;

import ru.csu.iit.master2026.oot.class07base.layers.service.ReportService;

/** Верхний слой: показывает отчёт. Зависит от сервиса, сервис — от DAO. */
public class ReportController {

    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    public String render() {
        long kopecks = service.revenue();
        return "Выручка: %d.%02d руб., лучший клиент: %s"
                .formatted(kopecks / 100, kopecks % 100, service.bestCustomer());
    }
}
