package ru.csu.iit.master2026.oot.class07orderflow;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.EvaluationResult;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

/** Правило зависимостей OrderFlow: стрелки идут внутрь — infra → app → domain. */
class ArchitectureTest {

    private static final JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("ru.csu.iit.master2026.oot.class07orderflow");

    @Test
    void domain_ни_от_кого_не_зависит() {
        noClasses().that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage("..app..", "..infra..", "..vendor..")
                .check(classes);
    }

    @Test
    void app_не_зависит_от_infra_нарушение_одно_main() {
        EvaluationResult result = noClasses().that().resideInAPackage("..app..")
                .should().dependOnClassesThat().resideInAPackage("..infra..")
                .evaluate(classes);

        assertThat(result.getFailureReport().getDetails())
                .isNotEmpty()
                .allMatch(line -> line.startsWith("Method <ru.csu.iit.master2026.oot.class07orderflow.app.Main.main("));
    }
}
