package com.chebh.p2p.application.requisition;

import com.chebh.p2p.domain.common.Money;

import java.util.List;

public record CreateRequisitionCommand(String requesterId, String description, List<Line> lines) {

	public CreateRequisitionCommand {
		lines = List.copyOf(lines);
	}

	public record Line(String description, int quantity, Money unitPrice) {
	}
}
