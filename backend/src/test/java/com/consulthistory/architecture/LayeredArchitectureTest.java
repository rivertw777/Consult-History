package com.consulthistory.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static org.assertj.core.api.Assertions.assertThat;

class LayeredArchitectureTest {

    private final JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.consulthistory");

    @Test
    void importsClasses() {
        assertThat(classes).isNotEmpty();  // guards against the silent zero-class import
    }

    @Test
    void layersOnlyCallDownward() {
        layeredArchitecture().consideringOnlyDependenciesInLayers()
                .layer("Controller").definedBy("..controller..")
                .layer("Service").definedBy("..service..")
                .layer("Mapper").definedBy("..mapper..")
                .layer("Client").definedBy("..client..")
                .whereLayer("Controller").mayNotBeAccessedByAnyLayer()
                .whereLayer("Service").mayOnlyBeAccessedByLayers("Controller", "Service")
                .whereLayer("Mapper").mayOnlyBeAccessedByLayers("Service")
                .whereLayer("Client").mayOnlyBeAccessedByLayers("Service")
                .withOptionalLayers(true)
                .check(classes);
    }

    @Test
    void domainModelHasNoFrameworkOrLayerDependencies() {
        noClasses().that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..controller..", "..service..", "..mapper..", "..dto..", "..client..",
                        "org.springframework..", "org.apache.ibatis..")
                .allowEmptyShould(true)
                .check(classes);
    }

    @Test
    void consultationDoesNotDependOnSummary() {
        noClasses().that().resideInAPackage("..consultation..")
                .should().dependOnClassesThat().resideInAPackage("..summary..")
                .allowEmptyShould(true)
                .check(classes);
    }

    @Test
    void mappersAreUsedOnlyWithinTheirDomain() {
        noClasses().that().resideOutsideOfPackage("..consultation..")
                .should().dependOnClassesThat().resideInAPackage("..consultation.mapper..")
                .check(classes);
        noClasses().that().resideOutsideOfPackage("..summary..")
                .should().dependOnClassesThat().resideInAPackage("..summary.mapper..")
                .check(classes);
    }
}
