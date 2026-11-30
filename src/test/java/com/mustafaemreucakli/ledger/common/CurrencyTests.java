package com.mustafaemreucakli.ledger.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class CurrencyTests {

	@Test
	void supportsOnlyTryUsdAndEur() {
		assertThat(Currency.values()).containsExactly(Currency.TRY, Currency.USD, Currency.EUR);
	}

	@ParameterizedTest
	@EnumSource(Currency.class)
	void allSupportedCurrenciesUseTwoMinorUnitDigits(Currency currency) {
		assertThat(currency.minorUnitDigits()).isEqualTo(2);
	}

	@ParameterizedTest
	@CsvSource({
			"TRY, TRY",
			"USD, USD",
			"EUR, EUR"
	})
	void parsesSupportedCurrencyCodes(String code, Currency expected) {
		assertThat(Currency.of(code)).isEqualTo(expected);
	}

	@Test
	void rejectsNullCurrencyCode() {
		assertThatThrownBy(() -> Currency.of(null))
				.isInstanceOf(NullPointerException.class)
				.hasMessageContaining("Currency code must not be null");
	}

	@ParameterizedTest
	@ValueSource(strings = { "GBP", "JPY", "try", "usd", "eur", "", "   ", "TRY ", " USD", "UNKNOWN" })
	void rejectsUnsupportedOrMalformedCurrencyCodes(String code) {
		assertThatThrownBy(() -> Currency.of(code))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("Unsupported currency");
	}

}
