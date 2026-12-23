package ru.csu.iit.master2026.oot.hw02orderflow.app;

/** Порт журнала аудита: куда и как пишется строка, решает тот, кто собирает приложение. */
public interface AuditLog {

    void record(String line);
}
