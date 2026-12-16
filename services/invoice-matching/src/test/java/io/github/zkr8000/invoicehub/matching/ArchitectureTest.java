package io.github.zkr8000.invoicehub.matching;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Hexagonal rules of ADR 5, checked at every build. */
@AnalyzeClasses(
    packages = "io.github.zkr8000.invoicehub.matching",
    importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest
  static final ArchRule domainIsPlainJava =
      noClasses()
          .that()
          .resideInAPackage("..matching.domain..")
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
          .resideInAPackage("..matching.application..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "..matching.adapter..",
              "jakarta.persistence..",
              "org.springframework.web..",
              "org.springframework.kafka..",
              "org.springframework.security..");

  @ArchTest
  static final ArchRule layers =
      layeredArchitecture()
          .consideringOnlyDependenciesInLayers()
          .layer("Domain")
          .definedBy("..matching.domain..")
          .layer("Application")
          .definedBy("..matching.application..")
          .layer("Adapters")
          .definedBy("..matching.adapter..")
          .layer("Config")
          .definedBy("..matching.config..")
          .whereLayer("Adapters")
          .mayOnlyBeAccessedByLayers("Config")
          .whereLayer("Application")
          .mayOnlyBeAccessedByLayers("Adapters", "Config")
          .whereLayer("Domain")
          .mayOnlyBeAccessedByLayers("Application", "Adapters", "Config");
}
