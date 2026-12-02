package com.chebh.p2p.domain.requisition;

import com.chebh.p2p.domain.common.DomainException;
import com.chebh.p2p.domain.common.Money;

import java.util.Objects;

public record RequisitionLine(String description, int quantity, Money unitPrice) {

	public RequisitionLine {
		Objects.requireNonNull(description, "description is required");
		Objects.requireNonNull(unitPrice, "unit price is required");
		description = description.trim();
		if (description.isEmpty() || description.length() > 500) {
			throw new DomainException("Line description must contain 1 to 500 characters");
		}
		if (quantity < 1) {
			throw new DomainException("Quantity must be greater than zero");
		}
	}

	public Money total() {
		return unitPrice.multiply(quantity);
	}
}
