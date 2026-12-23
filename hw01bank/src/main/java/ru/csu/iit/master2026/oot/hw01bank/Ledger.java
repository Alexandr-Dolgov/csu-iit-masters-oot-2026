package ru.csu.iit.master2026.oot.hw01bank;
import java.util.ArrayList;
import java.util.List;
/** Журнал операций: выполняет команды и отменяет последнюю выполненную. */
public final class Ledger {

    private final List<Command> history = new ArrayList<>();

    /** Выполняет команду и запоминает её. Если команда бросила исключение — она не запоминается. */
    public void run(Command command) {
        command.execute(); // Если тут упадет, в history ничего не добавится
        history.add(command);
    }

    /**
     * Отменяет последнюю выполненную команду и забывает её.
     * Если отмена бросила исключение — команда остаётся в журнале.
     *
     * @throws IllegalStateException если отменять нечего
     */
    public void undoLast() {
        if (history.isEmpty()) {
            throw new IllegalStateException("Нет операций для отмены");
        }

        Command last = history.get(history.size() - 1);
        last.undo();
        history.remove(history.size() - 1);
    }

    /** Сколько команд можно отменить. */
    public int size() {
        return history.size();
    }
}
