package io.github.zkr8000.invoicehub.kernel;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** A percentage such as 2 (for 2 %), kept as a decimal number of percent. */
public record Percentage(BigDecimal value) implements Comparable<Percentage> {

  private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

  public Percentage {
    Objects.requireNonNull(value, "value");
  }

  public static Percentage of(String value) {
    return new Percentage(new BigDecimal(value));
  }

  /**
   * Relative variance of {@code actual} against {@code reference}, in percent, rounded to two
   * decimals: (actual - reference) / reference * 100.
   *
   * @throws IllegalArgumentException if the reference is zero
   */
  public static Percentage variance(BigDecimal actual, BigDecimal reference) {
    if (reference.signum() == 0) {
      throw new IllegalArgumentException("Variance against a zero reference is undefined");
    }
    return new Percentage(
        actual
            .subtract(reference)
            .multiply(HUNDRED)
            .divide(reference.abs(), 2, RoundingMode.HALF_UP));
  }

  /** The value as a ratio: 20 % gives 0.20. */
  public BigDecimal asRatio() {
    return value.divide(HUNDRED);
  }

  public boolean isGreaterThan(Percentage other) {
    return compareTo(other) > 0;
  }

  @Override
  public int compareTo(Percentage other) {
    return value.compareTo(other.value);
  }

  @Override
  public String toString() {
    return value.stripTrailingZeros().toPlainString() + " %";
  }
}
