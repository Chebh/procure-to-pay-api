package com.chebh.p2p.api.requisition;

import com.chebh.p2p.api.requisition.dto.CreateRequisitionRequest;
import com.chebh.p2p.api.requisition.dto.DecisionRequest;
import com.chebh.p2p.api.requisition.dto.PageResponse;
import com.chebh.p2p.api.requisition.dto.RequisitionResponse;
import com.chebh.p2p.api.requisition.dto.UpdateRequisitionRequest;
import com.chebh.p2p.application.requisition.CreateRequisitionCommand;
import com.chebh.p2p.application.requisition.RequisitionService;
import com.chebh.p2p.domain.common.Money;
import com.chebh.p2p.domain.requisition.Requisition;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/requisitions")
@Validated
@Tag(name = "Requisitions")
public class RequisitionController {

	private final RequisitionService requisitions;

	public RequisitionController(RequisitionService requisitions) {
		this.requisitions = requisitions;
	}

	@PostMapping
	@PreAuthorize("hasRole('REQUESTER')")
	@Operation(summary = "Create a draft requisition")
	public ResponseEntity<RequisitionResponse> create(
			@Valid @RequestBody CreateRequisitionRequest request, Authentication authentication) {
		CreateRequisitionCommand command = new CreateRequisitionCommand(
				authentication.getName(),
				request.description(),
				request.lines().stream()
						.map(line -> new CreateRequisitionCommand.Line(line.description(), line.quantity(),
								new Money(line.unitPrice(), line.currency())))
						.toList());
		Requisition created = requisitions.create(command);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}").buildAndExpand(created.id().value()).toUri();
		return ResponseEntity.created(location).body(RequisitionResponse.from(created));
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('REQUESTER', 'APPROVER', 'MANAGER', 'AUDITOR', 'ADMIN')")
	@Operation(summary = "List requisitions visible to the caller")
	public PageResponse<RequisitionResponse> list(
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
			Authentication authentication) {
		boolean canViewAll = canViewAll(authentication);
		Page<RequisitionResponse> result = requisitions
				.list(authentication.getName(), canViewAll, PageRequest.of(page, size))
				.map(RequisitionResponse::from);
		return PageResponse.from(result);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasRole('REQUESTER')")
	@Operation(summary = "Edit a draft requisition using its current version")
	public RequisitionResponse edit(@PathVariable UUID id,
			@Valid @RequestBody UpdateRequisitionRequest request, Authentication authentication) {
		CreateRequisitionCommand command = new CreateRequisitionCommand(
				authentication.getName(), request.description(),
				request.lines().stream()
						.map(line -> new CreateRequisitionCommand.Line(line.description(), line.quantity(),
								new Money(line.unitPrice(), line.currency())))
						.toList());
		return RequisitionResponse.from(requisitions.edit(id, authentication.getName(), request.version(), command));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('REQUESTER', 'APPROVER', 'MANAGER', 'AUDITOR', 'ADMIN')")
	@Operation(summary = "Get a requisition")
	public RequisitionResponse get(@PathVariable UUID id, Authentication authentication) {
		return RequisitionResponse.from(requisitions.get(
				id, authentication.getName(), canViewAll(authentication)));
	}

	@PostMapping("/{id}/submit")
	@PreAuthorize("hasRole('REQUESTER')")
	@Operation(summary = "Submit a draft requisition for approval")
	public RequisitionResponse submit(@PathVariable UUID id, Authentication authentication) {
		return RequisitionResponse.from(requisitions.submit(id, authentication.getName()));
	}

	@PostMapping("/{id}/decision")
	@PreAuthorize("hasAnyRole('APPROVER','MANAGER','ADMIN')")
	@Operation(summary = "Approve or reject a submitted requisition")
	public RequisitionResponse decide(
			@PathVariable UUID id,
			@Valid @RequestBody DecisionRequest request,
			Authentication authentication) {
		return RequisitionResponse.from(requisitions.decide(
				id, authentication.getName(), request.approved(), request.comment()));
	}

	@PostMapping("/{id}/approve")
	@PreAuthorize("hasAnyRole('APPROVER','MANAGER','ADMIN')")
	@Operation(summary = "Approve a submitted requisition")
	public RequisitionResponse approve(@PathVariable UUID id, Authentication authentication) {
		return RequisitionResponse.from(requisitions.decide(id, authentication.getName(), true, null));
	}

	@PostMapping("/{id}/reject")
	@PreAuthorize("hasAnyRole('APPROVER','MANAGER','ADMIN')")
	@Operation(summary = "Reject a submitted requisition with a reason")
	public RequisitionResponse reject(@PathVariable UUID id,
			@Valid @RequestBody DecisionRequest request, Authentication authentication) {
		if (request.approved()) {
			throw new com.chebh.p2p.domain.common.DomainException("The reject endpoint cannot approve a requisition");
		}
		return RequisitionResponse.from(requisitions.decide(id, authentication.getName(), false, request.comment()));
	}

	private static boolean canViewAll(Authentication authentication) {
		return hasRole(authentication, "ROLE_APPROVER") || hasRole(authentication, "ROLE_MANAGER")
				|| hasRole(authentication, "ROLE_AUDITOR") || hasRole(authentication, "ROLE_ADMIN");
	}

	private static boolean hasRole(Authentication authentication, String role) {
		return authentication.getAuthorities().stream()
				.anyMatch(authority -> authority.getAuthority().equals(role));
	}
}
