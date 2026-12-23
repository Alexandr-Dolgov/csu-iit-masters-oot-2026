package ru.csu.iit.master2026.oot.class06base.doubles;

/** Пустышка: нужна, чтобы заполнить параметр конструктора. Вызов — ошибка теста. */
class DummyAuditLog implements AuditLog {

    @Override
    public void record(String event) {
        throw new AssertionError("пустышку не должны вызывать");
    }
}
