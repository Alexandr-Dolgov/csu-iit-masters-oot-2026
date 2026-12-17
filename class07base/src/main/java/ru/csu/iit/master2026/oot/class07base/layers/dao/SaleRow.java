package ru.csu.iit.master2026.oot.class07base.layers.dao;

/** Строка таблицы sales: так продажа выглядит для базы. Возврат — отрицательная сумма. */
public record SaleRow(String customer, long kopecks) {
}
