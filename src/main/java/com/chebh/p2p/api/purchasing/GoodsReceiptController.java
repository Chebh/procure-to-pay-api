package com.chebh.p2p.api.purchasing;

import com.chebh.p2p.api.purchasing.dto.GoodsReceiptResponse;
import com.chebh.p2p.api.purchasing.dto.ReceiveGoodsRequest;
import com.chebh.p2p.application.purchasing.ProcurementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/goods-receipts")
@Tag(name = "Goods Receipts")
public class GoodsReceiptController {
	private final ProcurementService procurement;
	public GoodsReceiptController(ProcurementService procurement) { this.procurement = procurement; }

	@PostMapping
	@PreAuthorize("hasAnyRole('FINANCE','ADMIN')")
	@Operation(summary = "Record a partial or complete goods receipt against an issued purchase order")
	public GoodsReceiptResponse receive(@Valid @RequestBody ReceiveGoodsRequest request,
			Authentication authentication) {
		return GoodsReceiptResponse.from(procurement.receiveGoods(request, authentication.getName()));
	}
}
