package ru.csu.iit.master2026.oot.hw02orderflow.app;

/** Куда записывать операции хранилища. */
public interface AuditLog {

    void record(String line);
}
