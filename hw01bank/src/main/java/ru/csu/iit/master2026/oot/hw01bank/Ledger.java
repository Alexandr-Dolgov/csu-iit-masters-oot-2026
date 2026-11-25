package ru.csu.iit.master2026.oot.hw01bank;

import java.util.ArrayList;
import java.util.List;

public class Ledger {

    private final List<Command> history = new ArrayList<>();

    public void run(Command command) {
        // 1. Выполняем команду. Если она кинет ошибку, мы не дойдем до add()
        command.execute();
        // 2. Если выполнилась успешно - запоминаем
        history.add(command);
    }

    public void undoLast() {
        if (history.isEmpty()) {
            throw new IllegalStateException("Нет операций для отмены");
        }

        // Берем последнюю команду, но пока НЕ удаляем из списка
        Command last = history.get(history.size() - 1);

        // Пытаемся отменить. Если кинет ошибку - команда останется в списке (как и требуется)
        last.undo();

        // Если отмена прошла успешно - удаляем из истории
        history.remove(history.size() - 1);
    }

    public int size() {
        return history.size();
    }
}