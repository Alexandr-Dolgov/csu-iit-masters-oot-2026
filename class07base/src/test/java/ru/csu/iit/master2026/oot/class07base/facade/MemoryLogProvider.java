package ru.csu.iit.master2026.oot.class07base.facade;

import java.util.ArrayList;
import java.util.List;

/** Адаптер порта для тестов: журнал в памяти. Объявлен в META-INF/services в тестовых ресурсах. */
public class MemoryLogProvider implements LogProvider {

    static final List<String> lines = new ArrayList<>();

    @Override
    public Log logger(String name) {
        return message -> lines.add(name + ": " + message);
    }
}
