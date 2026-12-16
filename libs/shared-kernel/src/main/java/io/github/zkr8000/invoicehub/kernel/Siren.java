package io.github.zkr8000.invoicehub.kernel;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * French company identifier: nine digits whose last digit is a Luhn check digit.
 *
 * <p>The e-invoicing reform makes the SIREN of seller and buyer mandatory on every invoice.
 */
public record Siren(String value) {

  private static final Pattern NINE_DIGITS = Pattern.compile("\\d{9}");

  public Siren {
    Objects.requireNonNull(value, "value");
    if (!isValid(value)) {
      throw new IllegalArgumentException("Invalid SIREN: " + value);
    }
  }

  public static boolean isValid(String candidate) {
    return candidate != null && NINE_DIGITS.matcher(candidate).matches() && luhn(candidate);
  }

  private static boolean luhn(String digits) {
    int sum = 0;
    for (int i = 0; i < digits.length(); i++) {
      int digit = digits.charAt(digits.length() - 1 - i) - '0';
      if (i % 2 == 1) {
        digit *= 2;
        if (digit > 9) {
          digit -= 9;
        }
      }
      sum += digit;
    }
    return sum % 10 == 0;
  }

  @Override
  public String toString() {
    return value;
  }
}
