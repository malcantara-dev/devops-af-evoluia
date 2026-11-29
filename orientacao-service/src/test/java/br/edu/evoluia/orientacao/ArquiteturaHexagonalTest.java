package br.edu.evoluia.orientacao;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class ArquiteturaHexagonalTest {

    private final JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("br.edu.evoluia.orientacao");

    @Test
    void dominioNaoDependeDeFrameworkNemDeAdapters() {
        noClasses().that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta.persistence..",
                        "..adapter..", "..application..")
                .check(classes);
    }

    @Test
    void casoDeUsoNaoConheceSpringAiNemHttp() {
        noClasses().that().resideInAPackage("..application..")
                .should().dependOnClassesThat().resideInAnyPackage("..adapter..", "org.springframework.ai..",
                        "org.springframework.web..", "jakarta.persistence..")
                .check(classes);
    }
}
