package com.example.ddd.analytics;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class CqrsSeparationTest {

    private final JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.example.ddd");

    @Test
    void queryService_mustNotDependOnCommandSideRepositories() {
        noClasses()
                .that().resideInAPackage("..analytics..")
                .should().dependOnClassesThat()
                .resideInAPackage("..orders..")
                .because("Query-сторона CQRS не должна зависеть от командной стороны (PostgreSQL)")
                .check(classes);
    }
}