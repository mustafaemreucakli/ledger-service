package com.mustafaemreucakli.ledger.common;

import java.util.Objects;

public enum Currency {

	TRY(2),
	USD(2),
	EUR(2);

	private final int minorUnitDigits;

	Currency(int minorUnitDigits) {
		this.minorUnitDigits = minorUnitDigits;
	}

	public int minorUnitDigits() {
		return minorUnitDigits;
	}

	public static Currency of(String code) {
		Objects.requireNonNull(code, "Currency code must not be null");
		return switch (code) {
			case "TRY" -> TRY;
			case "USD" -> USD;
			case "EUR" -> EUR;
			default -> throw new IllegalArgumentException("Unsupported currency: " + code);
		};
	}

}
