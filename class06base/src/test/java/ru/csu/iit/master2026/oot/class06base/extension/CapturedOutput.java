package ru.csu.iit.master2026.oot.class06base.extension;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Что тест напечатал в System.out. Тест получает его параметром — его подставляет расширение. */
public final class CapturedOutput {

    private final ByteArrayOutputStream buffer;

    CapturedOutput(ByteArrayOutputStream buffer) {
        this.buffer = buffer;
    }

    public List<String> lines() {
        return buffer.toString(StandardCharsets.UTF_8).lines().toList();
    }
}
