package com.chebh.p2p.api.requisition.dto;

import com.chebh.p2p.domain.requisition.Requisition;
import com.chebh.p2p.domain.requisition.RequisitionLine;
import com.chebh.p2p.domain.requisition.RequisitionStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RequisitionResponse(
		UUID id,
		String requesterId,
		String description,
		RequisitionStatus status,
		List<LineResponse> lines,
		BigDecimal total,
		String currency,
		Instant createdAt,
		Instant updatedAt,
		String decisionComment,
		long version) {

	public static RequisitionResponse from(Requisition requisition) {
		return new RequisitionResponse(
				requisition.id().value(),
				requisition.requesterId(),
				requisition.description(),
				requisition.status(),
				requisition.lines().stream().map(LineResponse::from).toList(),
				requisition.total().amount(),
				requisition.total().currency(),
				requisition.createdAt(),
				requisition.updatedAt(),
				requisition.decisionComment(),
				requisition.version());
	}

	public record LineResponse(
			String description,
			int quantity,
			BigDecimal unitPrice,
			String currency,
			BigDecimal total) {

		private static LineResponse from(RequisitionLine line) {
			return new LineResponse(line.description(), line.quantity(), line.unitPrice().amount(),
					line.unitPrice().currency(), line.total().amount());
		}
	}
}
