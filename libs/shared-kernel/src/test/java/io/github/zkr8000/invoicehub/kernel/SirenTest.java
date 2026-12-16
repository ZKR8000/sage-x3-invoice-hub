package io.github.zkr8000.invoicehub.kernel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SirenTest {

  @ParameterizedTest
  @ValueSource(strings = {"123456782", "111111118", "987654324"})
  void acceptsNineDigitsWithAValidCheckDigit(String value) {
    assertThat(Siren.isValid(value)).isTrue();
    assertThat(new Siren(value).value()).isEqualTo(value);
  }

  @ParameterizedTest
  @ValueSource(strings = {"123456783", "12345678", "1234567890", "73282932A", ""})
  void rejectsAnythingElse(String value) {
    assertThat(Siren.isValid(value)).isFalse();
    assertThatIllegalArgumentException().isThrownBy(() -> new Siren(value));
  }
}
