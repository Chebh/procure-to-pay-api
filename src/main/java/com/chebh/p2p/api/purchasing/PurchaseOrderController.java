package com.chebh.p2p.api.purchasing;

import com.chebh.p2p.api.purchasing.dto.CreatePurchaseOrderRequest;
import com.chebh.p2p.api.purchasing.dto.PurchaseOrderResponse;
import com.chebh.p2p.application.purchasing.ProcurementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/purchase-orders")
@Tag(name = "Purchase Orders")
public class PurchaseOrderController {
	private final ProcurementService procurement;
	public PurchaseOrderController(ProcurementService procurement) { this.procurement = procurement; }

	@PostMapping
	@PreAuthorize("hasAnyRole('BUYER','ADMIN')")
	@Operation(summary = "Create a draft purchase order from an approved requisition")
	public PurchaseOrderResponse create(@Valid @RequestBody CreatePurchaseOrderRequest request,
			Authentication authentication) {
		return PurchaseOrderResponse.from(procurement.createPurchaseOrder(
				request.requisitionId(), request.supplierName(), authentication.getName()));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('BUYER','FINANCE','AUDITOR','ADMIN')")
	@Operation(summary = "Get a purchase order")
	public PurchaseOrderResponse get(@PathVariable UUID id) {
		return PurchaseOrderResponse.from(procurement.getPurchaseOrder(id));
	}

	@PostMapping("/{id}/issue")
	@PreAuthorize("hasAnyRole('BUYER','ADMIN')")
	@Operation(summary = "Issue a draft purchase order")
	public PurchaseOrderResponse issue(@PathVariable UUID id, Authentication authentication) {
		return PurchaseOrderResponse.from(procurement.issuePurchaseOrder(id, authentication.getName()));
	}

	@PostMapping("/{id}/close")
	@PreAuthorize("hasAnyRole('BUYER','ADMIN')")
	@Operation(summary = "Close a fully received and fully invoiced purchase order")
	public PurchaseOrderResponse close(@PathVariable UUID id, Authentication authentication) {
		return PurchaseOrderResponse.from(procurement.closePurchaseOrder(id, authentication.getName()));
	}
}
