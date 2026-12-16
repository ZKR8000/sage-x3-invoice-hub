package io.github.zkr8000.invoicehub.notification;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Hexagonal rules of ADR 5, checked at every build. */
@AnalyzeClasses(
    packages = "io.github.zkr8000.invoicehub.notification",
    importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest
  static final ArchRule domainIsPlainJava =
      noClasses()
          .that()
          .resideInAPackage("..notification.domain..")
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
          .resideInAPackage("..notification.application..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "..notification.adapter..",
              "jakarta.persistence..",
              "org.springframework.web..",
              "org.springframework.kafka..",
              "org.springframework.security..");

  @ArchTest
  static final ArchRule layers =
      layeredArchitecture()
          .consideringOnlyDependenciesInLayers()
          .layer("Domain")
          .definedBy("..notification.domain..")
          .layer("Application")
          .definedBy("..notification.application..")
          .layer("Adapters")
          .definedBy("..notification.adapter..")
          .layer("Config")
          .definedBy("..notification.config..")
          .whereLayer("Adapters")
          .mayOnlyBeAccessedByLayers("Config")
          .whereLayer("Application")
          .mayOnlyBeAccessedByLayers("Adapters", "Config")
          .whereLayer("Domain")
          .mayOnlyBeAccessedByLayers("Application", "Adapters", "Config");
}
