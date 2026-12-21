package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.app.AuditLog;

import java.util.ArrayList;
import java.util.List;

public final class InMemoryAuditLog implements AuditLog {

    private final List<String> entries = new ArrayList<>();

    @Override
    public void record(String line) {
        entries.add(line);
    }

    public List<String> entries() {
        return List.copyOf(entries);
    }
}
