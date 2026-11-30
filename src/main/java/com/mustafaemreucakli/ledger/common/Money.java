package com.mustafaemreucakli.ledger.common;

import java.util.Objects;

public record Money(long amount, Currency currency) {

	public Money {
		Objects.requireNonNull(currency, "Currency must not be null");
	}

	public static Money of(long amount, Currency currency) {
		return new Money(amount, currency);
	}

	public static Money of(long amount, String currencyCode) {
		return new Money(amount, Currency.of(currencyCode));
	}

	public static Money zero(Currency currency) {
		return new Money(0L, currency);
	}

	public Money add(Money other) {
		Objects.requireNonNull(other, "Other money must not be null");
		requireSameCurrency(other);
		return new Money(Math.addExact(this.amount, other.amount), this.currency);
	}

	public Money subtract(Money other) {
		Objects.requireNonNull(other, "Other money must not be null");
		requireSameCurrency(other);
		return new Money(Math.subtractExact(this.amount, other.amount), this.currency);
	}

	public Money negate() {
		return new Money(Math.negateExact(this.amount), this.currency);
	}

	public boolean isZero() {
		return amount == 0L;
	}

	public boolean isPositive() {
		return amount > 0L;
	}

	public boolean isNegative() {
		return amount < 0L;
	}

	private void requireSameCurrency(Money other) {
		if (this.currency != other.currency) {
			throw new IllegalArgumentException(
					"Currency mismatch: cannot combine " + this.currency + " and " + other.currency);
		}
	}

}
