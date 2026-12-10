package ru.csu.iit.master2026.oot.class06base.doubles;

/** Журнал безопасности: кто и когда менял пароль. */
public interface AuditLog {

    void record(String event);
}
