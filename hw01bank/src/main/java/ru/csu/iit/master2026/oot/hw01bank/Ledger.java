package ru.csu.iit.master2026.oot.hw01bank;

import java.util.ArrayDeque;
import java.util.Deque;

/** Журнал операций: выполняет команды и отменяет последнюю выполненную. */
public final class Ledger {

    private final Deque<Command> history = new ArrayDeque<>();

    public void run(Command command) {
        command.execute();
        history.push(command);
    }

    /**
     * Отменяет последнюю выполненную команду и забывает её.
     * Если отмена бросила исключение — команда остаётся в журнале.
     *
     * @throws IllegalStateException если отменять нечего
     */
    public void undoLast() {
        Command last = history.peek();
        if (last == null) {
            throw new IllegalStateException("Нет операций для отмены");
        }

        last.undo();
        history.pop();
    }

    public int size() {
        return history.size();
    }
}
