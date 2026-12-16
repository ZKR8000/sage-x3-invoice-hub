# 6. Money as BigDecimal with explicit currency and rounding

Status: accepted

## Decision

A `Money` value object holds a `BigDecimal` and a currency. Amounts are rounded half-up to the cent only when a rule says so (line total, VAT by rate). Doubles are never used for money. Comparisons of totals are exact to the cent.

## Consequences

No floating-point surprises in totals or VAT checks. Every rounding point is visible in the code.
