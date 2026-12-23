package ru.csu.iit.master2026.oot.class07base.hexagonal.core;

import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;

/** Те же правила отчёта, что в layers.service. Зависят только от порта: стрелка идёт внутрь, к ядру. */
public class SalesReport {

    private final SalesSource sales;

    public SalesReport(SalesSource sales) {
        this.sales = sales;
    }

    /** Выручка в копейках: возвраты вычитаются. */
    public long revenue() {
        return sales.all().stream().mapToLong(Sale::kopecks).sum();
    }

    /** Клиент с наибольшей суммой покупок за вычетом возвратов. */
    public String bestCustomer() {
        Map<String, Long> byCustomer = sales.all().stream()
                .collect(Collectors.groupingBy(Sale::customer, Collectors.summingLong(Sale::kopecks)));
        return byCustomer.entrySet().stream()
                .max(Map.Entry.comparingByValue(Comparator.naturalOrder()))
                .map(Map.Entry::getKey)
                .orElse("—");
    }
}
