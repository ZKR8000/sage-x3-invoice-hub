package io.github.zkr8000.invoicehub.testsupport;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Hexagonal rules of ADR 5, the same for every service. A service checks them with:
 *
 * <pre>{@code
 * @AnalyzeClasses(packages = "io.github.zkr8000.invoicehub.<service>",
 *     importOptions = ImportOption.DoNotIncludeTests.class)
 * class ArchitectureTest {
 *   @ArchTest static final ArchTests hexagonal = ArchTests.in(HexagonalArchitectureRules.class);
 * }
 * }</pre>
 */
public final class HexagonalArchitectureRules {

  private static final String DOMAIN = "..domain..";
  private static final String APPLICATION = "..application..";
  private static final String ADAPTERS = "..adapter..";
  private static final String CONFIG = "..config..";

  @ArchTest
  static final ArchRule domainIsPlainJava =
      noClasses()
          .that()
          .resideInAPackage(DOMAIN)
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "org.springframework..",
              "jakarta.persistence..",
              "org.apache.kafka..",
              "tools.jackson..",
              "com.fasterxml.jackson..")
          .because("the domain is plain Java (ADR 5)");

  @ArchTest
  static final ArchRule applicationDoesNotKnowTheAdapters =
      noClasses()
          .that()
          .resideInAPackage(APPLICATION)
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              ADAPTERS,
              "jakarta.persistence..",
              "org.springframework.web..",
              "org.springframework.kafka..",
              "org.springframework.security..")
          .because("use cases reach infrastructure only through ports (ADR 5)");

  @ArchTest
  static final ArchRule layers =
      layeredArchitecture()
          .consideringOnlyDependenciesInLayers()
          .layer("Domain")
          .definedBy(DOMAIN)
          .layer("Application")
          .definedBy(APPLICATION)
          .layer("Adapters")
          .definedBy(ADAPTERS)
          .layer("Config")
          .definedBy(CONFIG)
          .whereLayer("Adapters")
          .mayOnlyBeAccessedByLayers("Config")
          .whereLayer("Application")
          .mayOnlyBeAccessedByLayers("Adapters", "Config")
          .whereLayer("Domain")
          .mayOnlyBeAccessedByLayers("Application", "Adapters", "Config");

  private HexagonalArchitectureRules() {}
}
