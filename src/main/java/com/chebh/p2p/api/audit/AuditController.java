package com.chebh.p2p.api.audit;

import com.chebh.p2p.domain.common.ResourceNotFoundException;
import com.chebh.p2p.infrastructure.persistence.AuditLogRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/audit")
@Tag(name = "Audit")
public class AuditController {
	private static final Set<String> ENTITY_TYPES =
			Set.of("REQUISITION", "PURCHASE_ORDER", "GOODS_RECEIPT", "INVOICE");
	private final AuditLogRepository auditLogs;
	public AuditController(AuditLogRepository auditLogs) { this.auditLogs = auditLogs; }

	@GetMapping
	@PreAuthorize("hasAnyRole('AUDITOR','FINANCE','ADMIN')")
	@Operation(summary = "Get append-only audit events for one entity")
	public java.util.List<AuditEventResponse> get(
			@RequestParam String entityType, @RequestParam UUID entityId) {
		if (!ENTITY_TYPES.contains(entityType)) {
			throw new com.chebh.p2p.domain.common.DomainException("Unsupported audit entity type");
		}
		var events = auditLogs.findAllByEntityTypeAndEntityIdOrderByOccurredAtAsc(entityType, entityId);
		if (events.isEmpty()) {
			throw new ResourceNotFoundException("Audit history not found");
		}
		return events.stream().map(AuditEventResponse::from).toList();
	}
}
