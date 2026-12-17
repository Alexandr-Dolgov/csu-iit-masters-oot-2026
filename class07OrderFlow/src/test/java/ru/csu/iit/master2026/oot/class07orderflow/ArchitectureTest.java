package ru.csu.iit.master2026.oot.class07orderflow;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/** Правило зависимостей OrderFlow: стрелки идут внутрь — infra → app → domain; boot собирает всех. */
class ArchitectureTest {

    private static final JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("ru.csu.iit.master2026.oot.class07orderflow");

    @Test
    void domain_ни_от_кого_не_зависит() {
        noClasses().that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage("..app..", "..infra..", "..vendor..", "..boot..")
                .check(classes);
    }

    @Test
    void app_не_зависит_от_infra() {
        noClasses().that().resideInAPackage("..app..")
                .should().dependOnClassesThat().resideInAnyPackage("..infra..", "..vendor..", "..boot..")
                .check(classes);
    }

    @Test
    void сторонний_клиент_видит_только_infra() {
        classes().that().resideInAPackage("..vendor..")
                .should().onlyHaveDependentClassesThat().resideInAnyPackage("..vendor..", "..infra..")
                .check(classes);
    }

    @Test
    void от_корня_композиции_не_зависит_никто() {
        noClasses().that().resideOutsideOfPackage("..boot..")
                .should().dependOnClassesThat().resideInAPackage("..boot..")
                .check(classes);
    }
}
