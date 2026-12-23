package ru.csu.iit.master2026.oot.class07base.archunit;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.EvaluationResult;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static org.assertj.core.api.Assertions.assertThat;

/** Архитектура — тоже тест: ArchUnit читает байт-код и проверяет, кто от кого зависит. */
class ArchitectureRulesTest {

    private static final JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("ru.csu.iit.master2026.oot.class07base");

    /** Правило зависимостей: правила отчёта не знают ни внешнего пакета, ни JDBC. */
    private static ArchRule rulesKnowNothingOutside(String rules, String outside) {
        return noClasses().that().resideInAPackage(rules)
                .should().dependOnClassesThat().resideInAnyPackage(outside, "java.sql..");
    }

    @Test
    void слои_правило_зависимостей_нарушено_сервис_знает_dao() {
        EvaluationResult result = rulesKnowNothingOutside("..layers.service..", "..layers.dao..")
                .evaluate(classes);

        assertThat(result.hasViolation()).isTrue();
        assertThat(result.getFailureReport().getDetails())
                .anyMatch(line -> line.contains("ReportService") && line.contains("JdbcSalesDao"));
    }

    @Test
    void шестиугольник_правило_зависимостей_держится() {
        rulesKnowNothingOutside("..hexagonal.core..", "..hexagonal.adapter..").check(classes);
    }

    @Test
    void слои_при_этом_соблюдены_каждый_зовёт_только_нижний() {
        layeredArchitecture().consideringOnlyDependenciesInLayers()
                .layer("Web").definedBy("..layers.web..")
                .layer("Service").definedBy("..layers.service..")
                .layer("Dao").definedBy("..layers.dao..")
                .whereLayer("Web").mayNotBeAccessedByAnyLayer()
                .whereLayer("Service").mayOnlyBeAccessedByLayers("Web")
                .whereLayer("Dao").mayOnlyBeAccessedByLayers("Service")
                .check(classes);
    }

    @Test
    void шестиугольник_тем_же_языком_ядро_зовут_только_адаптеры() {
        layeredArchitecture().consideringOnlyDependenciesInLayers()
                .layer("Adapter").definedBy("..hexagonal.adapter..")
                .layer("Core").definedBy("..hexagonal.core..")
                .whereLayer("Adapter").mayNotBeAccessedByAnyLayer()
                .whereLayer("Core").mayOnlyBeAccessedByLayers("Adapter")
                .check(classes);
    }

    @Test
    void между_пакетами_нет_циклов() {
        slices().matching("..class07base.(*).(*)..").should().beFreeOfCycles().check(classes);
    }
}
