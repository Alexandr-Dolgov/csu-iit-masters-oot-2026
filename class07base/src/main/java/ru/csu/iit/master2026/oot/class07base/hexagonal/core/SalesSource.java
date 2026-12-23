package ru.csu.iit.master2026.oot.class07base.hexagonal.core;

import java.util.List;

/**
 * Порт: откуда ядру взять продажи. Интерфейс лежит в ядре и говорит словами ядра —
 * ни таблиц, ни SQL. Реализация — адаптер порта снаружи.
 */
public interface SalesSource {

    List<Sale> all();
}
