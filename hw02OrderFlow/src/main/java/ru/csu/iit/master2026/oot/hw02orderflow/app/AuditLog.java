package ru.csu.iit.master2026.oot.hw02orderflow.app;

/** Порт журнала аудита: куда писать строки — решает сборка. */
public interface AuditLog {

    void record(String line);
}