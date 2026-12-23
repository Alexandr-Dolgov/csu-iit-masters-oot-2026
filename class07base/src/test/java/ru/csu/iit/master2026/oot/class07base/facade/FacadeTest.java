package ru.csu.iit.master2026.oot.class07base.facade;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FacadeTest {

    private final ByteArrayOutputStream warnings = new ByteArrayOutputStream();
    private final PrintStream warningStream = new PrintStream(warnings, true, StandardCharsets.UTF_8);

    @Test
    void фасад_находит_провайдера_на_classpath() {
        new Checkout().pay("ORD-1", 3490);

        assertThat(MemoryLogProvider.lines)
                .contains(Checkout.class.getName() + ": Оплата ORD-1 на 3490 руб.");
    }

    @Test
    void без_провайдера_сообщения_теряются_с_предупреждением() {
        LogProvider provider = Logs.choose(List.of(), warningStream);

        provider.logger("any").info("никто не прочитает");

        assertThat(warnings.toString(StandardCharsets.UTF_8))
                .contains("провайдер не найден, сообщения теряются");
    }

    @Test
    void провайдеров_несколько_взят_первый() {
        MemoryLogProvider first = new MemoryLogProvider();
        LogProvider second = name -> message -> {
        };

        LogProvider chosen = Logs.choose(List.of(first, second), warningStream);

        assertThat(chosen).isSameAs(first);
        assertThat(warnings.toString(StandardCharsets.UTF_8)).contains("провайдеров 2, взят " + MemoryLogProvider.class.getName());
    }
}
