package com.chebh.p2p.domain.requisition;

import java.util.UUID;

public record RequisitionId(UUID value) {

	public RequisitionId {
		if (value == null) {
			throw new IllegalArgumentException("Requisition ID is required");
		}
	}

	public static RequisitionId generate() {
		return new RequisitionId(UUID.randomUUID());
	}
}
