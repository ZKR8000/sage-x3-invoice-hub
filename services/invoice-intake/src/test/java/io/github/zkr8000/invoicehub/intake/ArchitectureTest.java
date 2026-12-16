package io.github.zkr8000.invoicehub.intake;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Hexagonal rules of ADR 5, checked at every build. */
@AnalyzeClasses(
    packages = "io.github.zkr8000.invoicehub.intake",
    importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest
  static final ArchRule domainIsPlainJava =
      noClasses()
          .that()
          .resideInAPackage("..intake.domain..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "org.springframework..",
              "jakarta.persistence..",
              "org.apache.kafka..",
              "tools.jackson..");

  @ArchTest
  static final ArchRule applicationDoesNotKnowTheAdapters =
      noClasses()
          .that()
          .resideInAPackage("..intake.application..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "..intake.adapter..",
              "jakarta.persistence..",
              "org.springframework.web..",
              "org.springframework.kafka..");

  @ArchTest
  static final ArchRule layers =
      layeredArchitecture()
          .consideringOnlyDependenciesInLayers()
          .layer("Domain")
          .definedBy("..intake.domain..")
          .layer("Application")
          .definedBy("..intake.application..")
          .layer("Adapters")
          .definedBy("..intake.adapter..")
          .layer("Config")
          .definedBy("..intake.config..")
          .whereLayer("Adapters")
          .mayOnlyBeAccessedByLayers("Config")
          .whereLayer("Application")
          .mayOnlyBeAccessedByLayers("Adapters", "Config")
          .whereLayer("Domain")
          .mayOnlyBeAccessedByLayers("Application", "Adapters", "Config");
}
