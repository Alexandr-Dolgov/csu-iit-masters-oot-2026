package ru.csu.iit.master2026.oot.class07base.facade;

/** То, что видит код приложения: записать сообщение. Куда оно уйдёт — не его забота. */
public interface Log {

    void info(String message);
}
