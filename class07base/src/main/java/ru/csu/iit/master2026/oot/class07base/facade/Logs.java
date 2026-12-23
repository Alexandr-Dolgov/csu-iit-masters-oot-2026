package ru.csu.iit.master2026.oot.class07base.facade;

import java.io.PrintStream;
import java.util.List;
import java.util.ServiceLoader;

/**
 * Паттерн «Фасад»: одна точка входа {@link #get(Class)} вместо поиска, выбора и настройки реализации.
 * Реализацию выбирает classpath: какой провайдер лежит рядом, тот и работает. Так устроен SLF4J.
 */
public final class Logs {

    private static final LogProvider PROVIDER = choose(
            ServiceLoader.load(LogProvider.class).stream().map(ServiceLoader.Provider::get).toList(),
            System.err);

    private Logs() {
    }

    public static Log get(Class<?> type) {
        return PROVIDER.logger(type.getName());
    }

    /** Нет провайдера — сообщения теряются (NOP); несколько — берётся первый. Об этом фасад предупреждает. */
    static LogProvider choose(List<LogProvider> found, PrintStream warnings) {
        if (found.isEmpty()) {
            warnings.println("Logs: провайдер не найден, сообщения теряются");
            return name -> message -> {
            };
        }
        if (found.size() > 1) {
            warnings.println("Logs: провайдеров " + found.size() + ", взят " + found.getFirst().getClass().getName());
        }
        return found.getFirst();
    }
}
