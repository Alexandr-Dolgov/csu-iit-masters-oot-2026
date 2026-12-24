package ru.csu.iit.master2026.oot.hw01bank;

import java.util.ArrayDeque;
import java.util.Deque;

public final class Ledger {
    private final Deque<Command> history = new ArrayDeque<>();

    public void run(Command command) {
        command.execute(); // Если здесь исключение, оно улетит наружу, и push не выполнится
        history.push(command);
    }

    public void undoLast() {
        if (history.isEmpty()) {
            throw new IllegalStateException("Нечего отменять");
        }
        Command command = history.peek(); // Смотрим верхний элемент, но НЕ удаляем
        command.undo(); // Если здесь исключение, оно улетит наружу, а команда останется в журнале (как требуется)
        history.pop(); // Если исключений не было, удаляем команду из журнала
    }

    public int size() {
        return history.size();
    }
}