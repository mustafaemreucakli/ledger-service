# 0001. Money Representation

- **Status:** Accepted
- **Date:** 2026-12-01

## Context

This service is a double-entry financial ledger where every transaction consists of at least two ledger entries whose amounts sum to zero. Monetary calculations must be exact: binary floating-point rounding drift is unacceptable in accounting records.

The domain imposes the following rules and constraints:

- **Signed amounts:** Outflows from an account are negative (`< 0`) and inflows to an account are positive (`> 0`).
- **Closed currency set:** Only `TRY`, `USD`, and `EUR` are supported. Per ISO 4217, all three currencies use 2 minor unit digits (100 kuruş or cents per major unit).
- **Single-currency accounts:** Each account holds a single currency, and no currency conversion (FX) is performed. Combining amounts in different currencies is a domain error.
- **Immutability and overflow safety:** Monetary values must be immutable value objects and must fail fast on arithmetic overflow rather than wrapping silently.

## Decision

We will represent monetary values with an immutable Java 21 `record`, `Money`, holding:

- `long amount`: a signed 64-bit integer amount in minor units (kuruş / cents).
- `Currency currency`: a closed enum restricted to `TRY`, `USD`, and `EUR`, each declaring its ISO 4217 minor unit digits (`2`).

Specifically:

- `Money` rejects a `null` currency (`NullPointerException`), and `Currency.of(String)` rejects `null` (`NullPointerException`) or any code outside `{TRY, USD, EUR}` (`IllegalArgumentException`).
- Arithmetic operations (`add`, `subtract`) verify that both operands share the same `Currency`, throwing `IllegalArgumentException` on mismatch.
- All arithmetic (`add`, `subtract`, `negate`) uses Java's checked exact operations (`Math.addExact`, `Math.subtractExact`, `Math.negateExact`), throwing `ArithmeticException` on 64-bit signed overflow.
- When persistence tables are introduced in later tasks, monetary amounts will be stored as PostgreSQL `BIGINT` (signed 64-bit integer, matching Java `long` directly).

## Alternatives considered

- **`double` / `float` (IEEE 754 binary floating-point):** Rejected because base-10 fractions such as `0.10` cannot be represented exactly in binary, introducing silent rounding errors.
- **`java.math.BigDecimal`:** Exact and arbitrary precision, but requires strict scale and rounding mode discipline across the entire codebase, carries `equals` vs. `compareTo` pitfalls (`1.0` vs. `1.00`), and adds allocation overhead that is unnecessary when all supported currencies share fixed integer minor units and no fractional interest or FX calculations are in scope.
- **`javax.money` (JSR-354 / Moneta):** Introduces an external dependency and runtime complexity aimed at dynamic currency registries, exchange rates, and rounding providers that are explicitly out of scope.
- **`java.util.Currency`:** Represents the open ISO 4217 set, so it cannot enforce the closed `{TRY, USD, EUR}` restriction at compile time without wrapping it anyway.
- **Unsigned amount + explicit `DEBIT`/`CREDIT` direction flag:** Valid in traditional accounting systems, but requires directional branching in every sum and balance calculation. Signed minor-unit amounts allow the zero-sum invariant (`SUM(amount) = 0`) and balance updates (`balance + amount`) to be expressed directly.

## Consequences

- **Easier:** Exact integer arithmetic with zero rounding ambiguity; compact value representation; compile-time currency safety via the closed `Currency` enum; fail-fast overflow detection; direct 1:1 mapping to PostgreSQL `BIGINT`.
- **Harder / Trade-offs:**
  - External boundaries (future REST APIs, UIs, reports) must explicitly handle conversion and formatting between integer minor units and decimal major-unit representations using `Currency.minorUnitDigits()`.
  - `Long.MAX_VALUE` in minor units covers up to approximately `9.22 × 10^16` major units (for 2-digit currencies), which is ample for ledger balances, while `Math.negateExact(Long.MIN_VALUE)` throws `ArithmeticException` due to two's-complement asymmetry.
  - Supporting a currency with a different minor-unit scale (e.g., `JPY` with 0 or `KWD` with 3) or sub-minor-unit calculations (e.g., FX conversion or fractional interest accrual) in the future will require careful review or a superseding ADR.
