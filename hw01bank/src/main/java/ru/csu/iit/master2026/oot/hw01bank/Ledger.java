package ru.csu.iit.master2026.oot.hw01bank;

import java.util.ArrayList;

/** Журнал операций: выполняет команды и отменяет последнюю выполненную. */
public final class Ledger {
    private final ArrayList<Command> commands = new ArrayList<>();

    /** Выполняет команду и запоминает её. Если команда бросила исключение — она не запоминается. */
    public void run(Command command) {
        command.execute();
        commands.addLast(command);
    }

    /**
     * Отменяет последнюю выполненную команду и забывает её.
     * Если отмена бросила исключение — команда остаётся в журнале.
     *
     * @throws IllegalStateException если отменять нечего
     */
    public void undoLast() {
        if (commands.isEmpty()){
            throw new IllegalStateException("Отменять нечего");
        }
        Command command = commands.getLast();
        command.undo();
        commands.removeLast();
    }

    /** Сколько команд можно отменить. */
    public int size() {
        return commands.size();
    }
}
