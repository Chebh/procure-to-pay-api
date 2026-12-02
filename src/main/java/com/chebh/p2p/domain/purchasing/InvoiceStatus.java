package com.chebh.p2p.domain.purchasing;

public enum InvoiceStatus {
	RECEIVED,
	MATCHED,
	QUANTITY_MISMATCH,
	PRICE_MISMATCH,
	QUANTITY_AND_PRICE_MISMATCH,
	APPROVED_FOR_PAYMENT
}
