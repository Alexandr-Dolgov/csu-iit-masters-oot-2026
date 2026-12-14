package ru.csu.iit.master2026.oot.class06base.extension;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

@CaptureOutput
class ExtensionTest {

    @Test
    void чек_проверяется_по_выводу(CapturedOutput output) {
        Receipt receipt = new Receipt();
        receipt.add("Чайник", 2490);
        receipt.add("Кружка", 350);
        receipt.close();

        assertThat(output.lines()).containsExactly(
                "Чайник — 2490 руб.",
                "Кружка — 350 руб.",
                "ИТОГО: 2840 руб.");
    }

    @Test
    void у_каждого_теста_свой_буфер(CapturedOutput output) {
        System.out.println("только этот тест");

        assertThat(output.lines()).containsExactly("только этот тест");
    }

    @Test
    void встроенные_параметры_JUnit_тоже_ParameterResolver(TestInfo info, @TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("receipt.txt"), info.getDisplayName());

        assertThat(dir.resolve("receipt.txt")).hasContent("встроенные_параметры_JUnit_тоже_ParameterResolver(TestInfo, Path)");
    }
}
