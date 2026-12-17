package ru.csu.iit.master2026.oot.class07base.facade;

/**
 * Порт для реализаций журнала. Провайдер объявляет себя в файле
 * {@code META-INF/services/ru.csu.iit.master2026.oot.class07base.facade.LogProvider} — его находит ServiceLoader.
 */
public interface LogProvider {

    Log logger(String name);
}
