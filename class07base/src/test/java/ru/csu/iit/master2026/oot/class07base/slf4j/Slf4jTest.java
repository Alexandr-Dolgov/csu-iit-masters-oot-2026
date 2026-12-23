package ru.csu.iit.master2026.oot.class07base.slf4j;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.spi.SLF4JServiceProvider;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ServiceLoader;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

class Slf4jTest {

    @Test
    void провайдера_slf4j_находит_тот_же_ServiceLoader() {
        assertThat(ServiceLoader.load(SLF4JServiceProvider.class).stream())
                .extracting(provider -> provider.type().getName())
                .containsExactly("org.slf4j.simple.SimpleServiceProvider");
    }

    @Test
    void фабрика_логгеров_из_привязки_на_classpath() {
        assertThat(LoggerFactory.getILoggerFactory().getClass().getName())
                .isEqualTo("org.slf4j.simple.SimpleLoggerFactory");
    }

    @Test
    void slf4j_simple_пишет_в_stderr() {
        PrintStream original = System.err;
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        System.setErr(new PrintStream(err, true, StandardCharsets.UTF_8));
        try {
            new Checkout().pay("ORD-1", 3490);
        } finally {
            System.setErr(original);
        }

        assertThat(err.toString(StandardCharsets.UTF_8))
                .contains("INFO " + Checkout.class.getName() + " - Оплата ORD-1 на 3490 руб.");
    }

    @Test
    void код_знает_только_api_привязку_не_видит() {
        noClasses().should().dependOnClassesThat().resideInAPackage("org.slf4j.simple..")
                .check(new ClassFileImporter()
                        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                        .importPackages("ru.csu.iit.master2026.oot.class07base"));
    }
}
