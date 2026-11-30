package com.mustafaemreucakli.ledger.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class MoneyTests {

	@ParameterizedTest
	@EnumSource(Currency.class)
	void createsMoneyWithValidCurrency(Currency currency) {
		Money positive = Money.of(10_50L, currency);
		Money negative = Money.of(-2_25L, currency);
		Money zero = Money.zero(currency);

		assertThat(positive.amount()).isEqualTo(10_50L);
		assertThat(positive.currency()).isEqualTo(currency);
		assertThat(negative.amount()).isEqualTo(-2_25L);
		assertThat(negative.currency()).isEqualTo(currency);
		assertThat(zero.amount()).isZero();
		assertThat(zero.currency()).isEqualTo(currency);
	}

	@ParameterizedTest
	@CsvSource({
			"500, TRY, TRY",
			"-125, USD, USD",
			"0, EUR, EUR"
	})
	void createsMoneyFromCurrencyCode(long amount, String code, Currency expectedCurrency) {
		Money money = Money.of(amount, code);

		assertThat(money.amount()).isEqualTo(amount);
		assertThat(money.currency()).isEqualTo(expectedCurrency);
	}

	@Test
	void rejectsNullCurrency() {
		assertThatThrownBy(() -> new Money(100L, null))
				.isInstanceOf(NullPointerException.class)
				.hasMessageContaining("Currency must not be null");
		assertThatThrownBy(() -> Money.of(100L, (Currency) null))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> Money.of(100L, (String) null))
				.isInstanceOf(NullPointerException.class);
		assertThatThrownBy(() -> Money.zero(null))
				.isInstanceOf(NullPointerException.class);
	}

	@ParameterizedTest
	@ValueSource(strings = { "GBP", "JPY", "try", "", "   ", "USD ", "UNKNOWN" })
	void rejectsInvalidCurrencyCode(String invalidCode) {
		assertThatThrownBy(() -> Money.of(100L, invalidCode))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("Unsupported currency");
	}

	@ParameterizedTest
	@CsvSource({
			"1000, 250, 1250",
			"1000, -250, 750",
			"-1000, -250, -1250",
			"1000, -1000, 0"
	})
	void addsMoneyOfSameCurrency(long left, long right, long expected) {
		Money a = Money.of(left, Currency.TRY);
		Money b = Money.of(right, Currency.TRY);

		Money result = a.add(b);

		assertThat(result).isEqualTo(Money.of(expected, Currency.TRY));
		assertThat(a.amount()).isEqualTo(left);
		assertThat(b.amount()).isEqualTo(right);
	}

	@ParameterizedTest
	@CsvSource({
			"TRY, USD",
			"USD, EUR",
			"EUR, TRY"
	})
	void rejectsAddingDifferentCurrencies(Currency first, Currency second) {
		Money a = Money.of(100L, first);
		Money b = Money.of(200L, second);

		assertThatThrownBy(() -> a.add(b))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("Currency mismatch");
	}

	@Test
	void rejectsAddingNull() {
		Money money = Money.of(100L, Currency.TRY);

		assertThatThrownBy(() -> money.add(null))
				.isInstanceOf(NullPointerException.class)
				.hasMessageContaining("Other money must not be null");
	}

	@Test
	void throwsOnAdditionOverflow() {
		Money max = Money.of(Long.MAX_VALUE, Currency.TRY);
		Money one = Money.of(1L, Currency.TRY);
		Money min = Money.of(Long.MIN_VALUE, Currency.TRY);
		Money minusOne = Money.of(-1L, Currency.TRY);

		assertThatThrownBy(() -> max.add(one))
				.isInstanceOf(ArithmeticException.class);
		assertThatThrownBy(() -> min.add(minusOne))
				.isInstanceOf(ArithmeticException.class);
	}

	@Test
	void subtractsMoneyOfSameCurrency() {
		Money a = Money.of(1000L, Currency.USD);
		Money b = Money.of(350L, Currency.USD);

		assertThat(a.subtract(b)).isEqualTo(Money.of(650L, Currency.USD));
		assertThat(b.subtract(a)).isEqualTo(Money.of(-650L, Currency.USD));
	}

	@Test
	void rejectsSubtractingDifferentCurrencies() {
		Money a = Money.of(100L, Currency.USD);
		Money b = Money.of(50L, Currency.EUR);

		assertThatThrownBy(() -> a.subtract(b))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("Currency mismatch");
	}

	@Test
	void rejectsSubtractingNull() {
		Money money = Money.of(100L, Currency.EUR);

		assertThatThrownBy(() -> money.subtract(null))
				.isInstanceOf(NullPointerException.class)
				.hasMessageContaining("Other money must not be null");
	}

	@Test
	void throwsOnSubtractionOverflow() {
		Money min = Money.of(Long.MIN_VALUE, Currency.EUR);
		Money one = Money.of(1L, Currency.EUR);
		Money max = Money.of(Long.MAX_VALUE, Currency.EUR);
		Money minusOne = Money.of(-1L, Currency.EUR);

		assertThatThrownBy(() -> min.subtract(one))
				.isInstanceOf(ArithmeticException.class);
		assertThatThrownBy(() -> max.subtract(minusOne))
				.isInstanceOf(ArithmeticException.class);
	}

	@Test
	void negatesMoney() {
		assertThat(Money.of(500L, Currency.TRY).negate()).isEqualTo(Money.of(-500L, Currency.TRY));
		assertThat(Money.of(-500L, Currency.TRY).negate()).isEqualTo(Money.of(500L, Currency.TRY));
		assertThat(Money.zero(Currency.TRY).negate()).isEqualTo(Money.zero(Currency.TRY));
	}

	@Test
	void throwsOnNegateOverflow() {
		Money min = Money.of(Long.MIN_VALUE, Currency.TRY);

		assertThatThrownBy(min::negate)
				.isInstanceOf(ArithmeticException.class);
	}

	@Test
	void reportsSignPredicates() {
		Money zero = Money.zero(Currency.TRY);
		Money positive = Money.of(1L, Currency.TRY);
		Money negative = Money.of(-1L, Currency.TRY);

		assertThat(zero.isZero()).isTrue();
		assertThat(zero.isPositive()).isFalse();
		assertThat(zero.isNegative()).isFalse();

		assertThat(positive.isZero()).isFalse();
		assertThat(positive.isPositive()).isTrue();
		assertThat(positive.isNegative()).isFalse();

		assertThat(negative.isZero()).isFalse();
		assertThat(negative.isPositive()).isFalse();
		assertThat(negative.isNegative()).isTrue();
	}

	@Test
	void supportsRecordValueEquality() {
		Money first = Money.of(250L, Currency.EUR);
		Money second = new Money(250L, Currency.EUR);
		Money differentCurrency = Money.of(250L, Currency.USD);

		assertThat(first).isEqualTo(second);
		assertThat(first.hashCode()).isEqualTo(second.hashCode());
		assertThat(first).isNotEqualTo(differentCurrency);
	}

}
