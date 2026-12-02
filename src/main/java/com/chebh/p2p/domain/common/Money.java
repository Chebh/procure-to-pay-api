package com.chebh.p2p.domain.common;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Locale;
import java.util.Objects;

public record Money(BigDecimal amount, String currency) {

	public Money {
		Objects.requireNonNull(amount, "amount is required");
		Objects.requireNonNull(currency, "currency is required");
		currency = currency.trim().toUpperCase(Locale.ROOT);
		try {
			Currency.getInstance(currency);
		} catch (IllegalArgumentException exception) {
			throw new DomainException("Currency must be a valid ISO 4217 code");
		}
		if (amount.signum() < 0 || amount.scale() > 4 || amount.precision() > 19) {
			throw new DomainException("Money amount must be non-negative and fit numeric(19,4)");
		}
		amount = amount.setScale(4, RoundingMode.UNNECESSARY);
	}

	public Money add(Money other) {
		if (!currency.equals(other.currency)) {
			throw new DomainException("Amounts with different currencies cannot be added");
		}
		return new Money(amount.add(other.amount), currency);
	}

	public Money multiply(int quantity) {
		if (quantity < 1) {
			throw new DomainException("Quantity must be greater than zero");
		}
		return new Money(amount.multiply(BigDecimal.valueOf(quantity)), currency);
	}
}
