package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.app.AuditLog;

import java.util.ArrayList;
import java.util.List;

/** Журнал аудита в памяти: копится и никуда не печатается. */
public final class InMemoryAuditLog implements AuditLog {

    private final List<String> lines = new ArrayList<>();

    @Override
    public void record(String line) {
        lines.add(line);
    }

    public List<String> lines() {
        return List.copyOf(lines);
    }
}
