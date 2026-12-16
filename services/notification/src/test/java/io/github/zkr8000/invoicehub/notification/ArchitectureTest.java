package io.github.zkr8000.invoicehub.notification;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;
import io.github.zkr8000.invoicehub.testsupport.HexagonalArchitectureRules;

@AnalyzeClasses(
    packages = "io.github.zkr8000.invoicehub.notification",
    importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest static final ArchTests hexagonal = ArchTests.in(HexagonalArchitectureRules.class);
}
