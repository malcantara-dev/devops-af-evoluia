package br.edu.evoluia.competencia;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/** As regras da arquitetura hexagonal deixam de ser combinacao e passam a quebrar o build. */
class ArquiteturaHexagonalTest {

    private final JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("br.edu.evoluia.competencia");

    @Test
    void dominioNaoDependeDeFrameworkNemDeAdapters() {
        noClasses().that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta.persistence..",
                        "..adapter..", "..application..")
                .check(classes);
    }

    @Test
    void casoDeUsoSoConheceAsPortas() {
        noClasses().that().resideInAPackage("..application..")
                .should().dependOnClassesThat().resideInAnyPackage("..adapter..", "org.springframework.web..",
                        "org.springframework.amqp..", "jakarta.persistence..")
                .check(classes);
    }
}
