package com.example.capitalcall;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

class PackageStructureTest {

    private static final String ROOT = "com.example.capitalcall";

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages(ROOT);

    @Test
    void paymentsUseCallsAndCallsUseFundsButNeverTheReverse() {
        layeredArchitecture().consideringOnlyDependenciesInLayers()
                .layer("payment").definedBy(ROOT + ".payment..")
                .layer("call").definedBy(ROOT + ".call..")
                .layer("fund").definedBy(ROOT + ".fund..")
                .whereLayer("payment").mayNotBeAccessedByAnyLayer()
                .whereLayer("call").mayOnlyBeAccessedByLayers("payment")
                .whereLayer("fund").mayOnlyBeAccessedByLayers("call", "payment")
                .check(CLASSES);
    }

    @Test
    void onlyApplicationWideClassesSitInTheRootPackage() {
        classes().that().doNotBelongToAnyOf(CapitalCallApplication.class, UnreadableBodyHandler.class)
                .should().resideOutsideOfPackage(ROOT)
                .check(CLASSES);
    }
}
