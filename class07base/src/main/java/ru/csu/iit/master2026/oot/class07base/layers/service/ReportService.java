package ru.csu.iit.master2026.oot.class07base.layers.service;

import ru.csu.iit.master2026.oot.class07base.layers.dao.JdbcSalesDao;
import ru.csu.iit.master2026.oot.class07base.layers.dao.SaleRow;

import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Слой сервиса: правила отчёта. Стрелка зависимости идёт вниз — к DAO, его строкам и, через них, к базе.
 * Правила о выручке знают, что продажи лежат в таблице.
 */
public class ReportService {

    private final JdbcSalesDao dao;

    public ReportService(JdbcSalesDao dao) {
        this.dao = dao;
    }

    /** Выручка в копейках: возвраты вычитаются. */
    public long revenue() {
        return dao.findAll().stream().mapToLong(SaleRow::kopecks).sum();
    }

    /** Клиент с наибольшей суммой покупок за вычетом возвратов. */
    public String bestCustomer() {
        Map<String, Long> byCustomer = dao.findAll().stream()
                .collect(Collectors.groupingBy(SaleRow::customer, Collectors.summingLong(SaleRow::kopecks)));
        return byCustomer.entrySet().stream()
                .max(Map.Entry.comparingByValue(Comparator.naturalOrder()))
                .map(Map.Entry::getKey)
                .orElse("—");
    }
}
