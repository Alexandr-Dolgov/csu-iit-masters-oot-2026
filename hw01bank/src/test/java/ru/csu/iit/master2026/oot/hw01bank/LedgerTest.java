package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LedgerTest {

    /** Команда-заглушка: считает вызовы и умеет притворяться падающей. */
    private static final class SpyCommand implements Command {
        int executeCalls;
        int undoCalls;
        boolean failExecute;
        boolean failUndo;

        @Override public void execute() {
            if (failExecute) throw new RuntimeException("execute failed");
            executeCalls++;
        }
        @Override public void undo() {
            if (failUndo) throw new RuntimeException("undo failed");
            undoCalls++;
        }
    }

    @Test
    void журнал_выполняет_команду() {
        Ledger ledger = new Ledger();
        SpyCommand cmd = new SpyCommand();

        ledger.run(cmd);

        assertEquals(1, cmd.executeCalls);
    }

    @Test
    void успешная_команда_попадает_в_журнал() {
        Ledger ledger = new Ledger();
        assertEquals(0, ledger.size());

        ledger.run(new SpyCommand());

        assertEquals(1, ledger.size());
    }

    @Test
    void неудачная_команда_не_попадает_в_журнал() {
        Ledger ledger = new Ledger();
        SpyCommand cmd = new SpyCommand();
        cmd.failExecute = true;

        assertThrows(RuntimeException.class, () -> ledger.run(cmd));
        assertEquals(0, ledger.size());
    }

    @Test
    void отмена_вызывает_undo_у_последней_команды() {
        Ledger ledger = new Ledger();
        SpyCommand cmd = new SpyCommand();

        ledger.run(cmd);
        ledger.undoLast();

        assertEquals(1, cmd.undoCalls);
    }

    @Test
    void отмена_удаляет_команду_из_журнала() {
        Ledger ledger = new Ledger();
        ledger.run(new SpyCommand());
        ledger.run(new SpyCommand());

        ledger.undoLast();

        assertEquals(1, ledger.size());
    }

    @Test
    void неудачная_отмена_оставляет_команду_в_журнале() {
        Ledger ledger = new Ledger();
        SpyCommand cmd = new SpyCommand();
        cmd.failUndo = true;
        ledger.run(cmd);

        assertThrows(RuntimeException.class, () -> ledger.undoLast());
        assertEquals(1, ledger.size());
    }

    @Test
    void отмена_пустого_журнала_бросает_исключение() {
        Ledger ledger = new Ledger();

        assertThrows(IllegalStateException.class, () -> ledger.undoLast());
        assertEquals(0, ledger.size());
    }

    @Test
    void отмена_идёт_в_обратном_порядке() {
        Ledger ledger = new Ledger();
        StringBuilder order = new StringBuilder();

        Command first = new Command() {
            @Override public void execute() { /* no-op */ }
            @Override public void undo() { order.append("first;"); }
        };
        Command second = new Command() {
            @Override public void execute() { /* no-op */ }
            @Override public void undo() { order.append("second;"); }
        };

        ledger.run(first);
        ledger.run(second);
        ledger.undoLast();
        ledger.undoLast();

        assertEquals("second;first;", order.toString());
    }

    @Test
    void журнал_сначала_выполняет_команду_потом_запоминает() {
        Ledger ledger = new Ledger();
        Command cmd = new Command() {
            @Override public void execute() {
                // во время execute команда ещё не в истории
                assertEquals(0, ledger.size());
            }
            @Override public void undo() { /* no-op */ }
        };

        ledger.run(cmd);
        assertEquals(1, ledger.size());
    }

    @Test
    void журнал_сначала_отменяет_потом_забывает() {
        Ledger ledger = new Ledger();
        Command cmd = new Command() {
            @Override public void execute() { /* no-op */ }
            @Override public void undo() {
                // во время undo команда ещё в истории
                assertEquals(1, ledger.size());
            }
        };

        ledger.run(cmd);
        ledger.undoLast();
    }
}
