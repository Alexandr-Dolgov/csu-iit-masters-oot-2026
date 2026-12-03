package ru.csu.iit.master2026.oot.hw01bank;

import java.util.ArrayDeque;
import java.util.Deque;

/** Журнал операций: выполняет команды и отменяет последнюю выполненную. */
public final class Ledger {

    private final Deque<Command> history = new ArrayDeque<>();

    /** Выполняет команду и запоминает её. */
    public void run(Command command) {
        command.execute();
        history.push(command);
    }

    public void undoLast() {
        if (history.isEmpty()) {
            throw new IllegalStateException("Нет операций для отмены");
        }

        Command command = history.peek();
        command.undo();
        history.pop();
    }

    public int size() {
        return history.size();
    }
}
