package com.chebh.p2p.api.purchasing;

import com.chebh.p2p.api.purchasing.dto.InvoiceResponse;
import com.chebh.p2p.api.purchasing.dto.ReceiveInvoiceRequest;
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
@RequestMapping("/api/v1/invoices")
@Tag(name = "Invoices")
public class InvoiceController {
	private final ProcurementService procurement;
	public InvoiceController(ProcurementService procurement) { this.procurement = procurement; }

	@PostMapping
	@PreAuthorize("hasAnyRole('FINANCE','ADMIN')")
	@Operation(summary = "Receive a supplier invoice")
	public InvoiceResponse receive(@Valid @RequestBody ReceiveInvoiceRequest request,
			Authentication authentication) {
		return InvoiceResponse.from(procurement.receiveInvoice(request, authentication.getName()));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('FINANCE','AUDITOR','ADMIN')")
	@Operation(summary = "Get a supplier invoice and match result")
	public InvoiceResponse get(@PathVariable UUID id) {
		return InvoiceResponse.from(procurement.getInvoice(id));
	}

	@PostMapping("/{id}/three-way-match")
	@PreAuthorize("hasAnyRole('FINANCE','ADMIN')")
	@Operation(summary = "Compare invoice quantities and prices with receipt and purchase order")
	public InvoiceResponse match(@PathVariable UUID id, Authentication authentication) {
		return InvoiceResponse.from(procurement.matchInvoice(id, authentication.getName()));
	}

	@PostMapping("/{id}/approve-payment")
	@PreAuthorize("hasAnyRole('FINANCE','ADMIN')")
	@Operation(summary = "Approve a successfully matched invoice for payment")
	public InvoiceResponse approvePayment(@PathVariable UUID id, Authentication authentication) {
		return InvoiceResponse.from(procurement.approvePayment(id, authentication.getName()));
	}
}
