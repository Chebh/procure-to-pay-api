package com.chebh.p2p.application.purchasing;

import com.chebh.p2p.api.purchasing.dto.ReceiveGoodsRequest;
import com.chebh.p2p.api.purchasing.dto.ReceiveInvoiceRequest;
import com.chebh.p2p.domain.audit.AuditLog;
import com.chebh.p2p.domain.common.AuditAction;
import com.chebh.p2p.domain.common.DomainException;
import com.chebh.p2p.domain.common.ResourceNotFoundException;
import com.chebh.p2p.domain.purchasing.InvoiceStatus;
import com.chebh.p2p.domain.purchasing.PurchaseOrderStatus;
import com.chebh.p2p.domain.requisition.RequisitionStatus;
import com.chebh.p2p.infrastructure.persistence.AuditLogJpaEntity;
import com.chebh.p2p.infrastructure.persistence.AuditLogRepository;
import com.chebh.p2p.infrastructure.persistence.GoodsReceiptJpaEntity;
import com.chebh.p2p.infrastructure.persistence.GoodsReceiptRepository;
import com.chebh.p2p.infrastructure.persistence.InvoiceJpaEntity;
import com.chebh.p2p.infrastructure.persistence.InvoiceRepository;
import com.chebh.p2p.infrastructure.persistence.PurchaseOrderJpaEntity;
import com.chebh.p2p.infrastructure.persistence.PurchaseOrderRepository;
import com.chebh.p2p.infrastructure.persistence.RequisitionJpaEntity;
import com.chebh.p2p.infrastructure.persistence.RequisitionRepository;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ProcurementService {
	private final RequisitionRepository requisitions;
	private final PurchaseOrderRepository purchaseOrders;
	private final GoodsReceiptRepository goodsReceipts;
	private final InvoiceRepository invoices;
	private final AuditLogRepository auditLogs;
	private final Clock clock;

	public ProcurementService(RequisitionRepository requisitions, PurchaseOrderRepository purchaseOrders,
			GoodsReceiptRepository goodsReceipts, InvoiceRepository invoices,
			AuditLogRepository auditLogs, Clock clock) {
		this.requisitions = requisitions;
		this.purchaseOrders = purchaseOrders;
		this.goodsReceipts = goodsReceipts;
		this.invoices = invoices;
		this.auditLogs = auditLogs;
		this.clock = clock;
	}

	@Transactional
	public PurchaseOrderJpaEntity createPurchaseOrder(UUID requisitionId, String supplier, String buyer) {
		RequisitionJpaEntity requisition = requisitions.findById(requisitionId)
				.orElseThrow(() -> new ResourceNotFoundException("Requisition not found"));
		var approvedRequisition = requisition.toDomain();
		if (approvedRequisition.status() != RequisitionStatus.APPROVED) {
			throw new DomainException("A purchase order can only be created from an approved requisition");
		}
		if (purchaseOrders.findByRequisitionId(requisitionId).isPresent()) {
			throw new DomainException("A purchase order already exists for this requisition");
		}
		Instant now = clock.instant();
		UUID id = UUID.randomUUID();
		List<PurchaseOrderJpaEntity.LineValue> lines = approvedRequisition.lines().stream()
				.map(line -> new PurchaseOrderJpaEntity.LineValue(UUID.randomUUID(), line.description(),
						line.quantity(), line.unitPrice().amount(), line.unitPrice().currency()))
				.toList();
		PurchaseOrderJpaEntity saved = purchaseOrders.saveAndFlush(
				PurchaseOrderJpaEntity.create(id, requisitionId, supplier.trim(), buyer, now, lines));
		recordAudit(requisitionId, "PURCHASE_ORDER", id, null, "DRAFT",
				buyer, AuditAction.PO_CREATED, now, "Purchase order created for " + supplier.trim());
		return saved;
	}

	@Transactional(readOnly = true)
	public PurchaseOrderJpaEntity getPurchaseOrder(UUID id) {
		return findPurchaseOrder(id);
	}

	@Transactional
	public PurchaseOrderJpaEntity issuePurchaseOrder(UUID id, String actor) {
		PurchaseOrderJpaEntity po = findPurchaseOrder(id);
		if (po.getStatus() != PurchaseOrderStatus.DRAFT) {
			throw new DomainException("Only draft purchase orders can be issued");
		}
		Instant now = clock.instant();
		po.changeStatus(PurchaseOrderStatus.ISSUED, now);
		PurchaseOrderJpaEntity saved = purchaseOrders.saveAndFlush(po);
		recordAudit(po.getRequisitionId(), "PURCHASE_ORDER", id, "DRAFT", "ISSUED",
				actor, AuditAction.PO_ISSUED, now, "Purchase order issued to supplier");
		return saved;
	}

	@Transactional
	public GoodsReceiptJpaEntity receiveGoods(ReceiveGoodsRequest request, String actor) {
		PurchaseOrderJpaEntity po = findPurchaseOrder(request.purchaseOrderId());
		if (po.getStatus() != PurchaseOrderStatus.ISSUED
				&& po.getStatus() != PurchaseOrderStatus.PARTIALLY_RECEIVED) {
			throw new DomainException("Goods can only be received against an issued purchase order");
		}
		Map<UUID, PurchaseOrderJpaEntity.LineValue> poLines = linesById(po);
		Set<UUID> receivedIds = new HashSet<>();
		Map<UUID, Integer> receivedBefore = receivedQuantities(request.purchaseOrderId());
		List<GoodsReceiptJpaEntity.LineValue> lines = new ArrayList<>();
		for (ReceiveGoodsRequest.LineRequest line : request.lines()) {
			PurchaseOrderJpaEntity.LineValue poLine = poLines.get(line.purchaseOrderLineId());
			if (poLine == null || !receivedIds.add(line.purchaseOrderLineId())) {
				throw new DomainException("Receipt lines must reference distinct lines on this purchase order");
			}
			int total = Math.addExact(receivedBefore.getOrDefault(line.purchaseOrderLineId(), 0), line.quantity());
			if (total > poLine.getQuantity()) {
				throw new DomainException("Received quantity cannot exceed the purchase order quantity");
			}
			lines.add(new GoodsReceiptJpaEntity.LineValue(line.purchaseOrderLineId(), line.quantity()));
		}
		Instant now = clock.instant();
		GoodsReceiptJpaEntity receipt = goodsReceipts.saveAndFlush(
				GoodsReceiptJpaEntity.create(UUID.randomUUID(), po.getId(), actor, now, lines));
		Map<UUID, Integer> receivedAfter = new HashMap<>(receivedBefore);
		for (GoodsReceiptJpaEntity.LineValue line : lines) {
			receivedAfter.merge(line.getPurchaseOrderLineId(), line.getQuantity(), Math::addExact);
		}
		boolean complete = po.getLines().stream()
				.allMatch(line -> receivedAfter.getOrDefault(line.getSourceLineId(), 0) == line.getQuantity());
		String oldStatus = po.getStatus().name();
		PurchaseOrderStatus newStatus = complete
				? PurchaseOrderStatus.FULLY_RECEIVED : PurchaseOrderStatus.PARTIALLY_RECEIVED;
		po.changeStatus(newStatus, now);
		purchaseOrders.saveAndFlush(po);
		recordAudit(po.getRequisitionId(), "GOODS_RECEIPT", receipt.getId(), null, "RECEIVED",
				actor, AuditAction.GOODS_RECEIVED, now, "Goods receipt recorded");
		recordAudit(po.getRequisitionId(), "PURCHASE_ORDER", po.getId(), oldStatus, newStatus.name(),
				actor, AuditAction.GOODS_RECEIVED, now, "Goods received against purchase order");
		return receipt;
	}

	@Transactional
	public InvoiceJpaEntity receiveInvoice(ReceiveInvoiceRequest request, String actor) {
		PurchaseOrderJpaEntity po = findPurchaseOrder(request.purchaseOrderId());
		if (po.getStatus() == PurchaseOrderStatus.DRAFT || po.getStatus() == PurchaseOrderStatus.CLOSED) {
			throw new DomainException("Invoices can only be received for an open, issued purchase order");
		}
		if (invoices.findByPurchaseOrderIdAndInvoiceNumber(po.getId(), request.invoiceNumber().trim()).isPresent()) {
			throw new DomainException("This supplier invoice number has already been received for this purchase order");
		}
		Map<UUID, PurchaseOrderJpaEntity.LineValue> poLines = linesById(po);
		Set<UUID> seen = new HashSet<>();
		List<InvoiceJpaEntity.LineValue> lines = request.lines().stream().map(line -> {
			PurchaseOrderJpaEntity.LineValue poLine = poLines.get(line.purchaseOrderLineId());
			if (poLine == null || !seen.add(line.purchaseOrderLineId())) {
				throw new DomainException("Invoice lines must reference distinct lines on this purchase order");
			}
			return new InvoiceJpaEntity.LineValue(line.purchaseOrderLineId(), line.quantity(),
					line.unitPrice(), line.currency());
		}).toList();
		Instant now = clock.instant();
		InvoiceJpaEntity invoice = invoices.saveAndFlush(InvoiceJpaEntity.create(
				UUID.randomUUID(), po.getId(), request.invoiceNumber().trim(), actor, now, lines));
		recordAudit(po.getRequisitionId(), "INVOICE", invoice.getId(), null, "RECEIVED",
				actor, AuditAction.INVOICE_RECEIVED, now, "Supplier invoice received: " + invoice.getInvoiceNumber());
		return invoice;
	}

	@Transactional
	public InvoiceJpaEntity matchInvoice(UUID id, String actor) {
		InvoiceJpaEntity invoice = findInvoice(id);
		if (invoice.getStatus() == InvoiceStatus.APPROVED_FOR_PAYMENT) {
			throw new DomainException("An approved invoice cannot be matched again");
		}
		PurchaseOrderJpaEntity po = findPurchaseOrder(invoice.getPurchaseOrderId());
		Map<UUID, PurchaseOrderJpaEntity.LineValue> poLines = linesById(po);
		Map<UUID, Integer> received = receivedQuantities(po.getId());
		Map<UUID, Integer> alreadyInvoiced = new HashMap<>();
		for (InvoiceJpaEntity prior : invoices.findAllByPurchaseOrderId(po.getId())) {
			if (prior.getId().equals(invoice.getId())
					|| (prior.getStatus() != InvoiceStatus.MATCHED
							&& prior.getStatus() != InvoiceStatus.APPROVED_FOR_PAYMENT)) {
				continue;
			}
			for (InvoiceJpaEntity.LineValue line : prior.getLines()) {
				alreadyInvoiced.merge(line.getPurchaseOrderLineId(), line.getQuantity(), Math::addExact);
			}
		}
		boolean quantityMismatch = false;
		boolean priceMismatch = false;
		for (InvoiceJpaEntity.LineValue line : invoice.getLines()) {
			PurchaseOrderJpaEntity.LineValue poLine = poLines.get(line.getPurchaseOrderLineId());
			if (poLine == null) {
				quantityMismatch = true;
				continue;
			}
			int unInvoicedReceived = received.getOrDefault(line.getPurchaseOrderLineId(), 0)
					- alreadyInvoiced.getOrDefault(line.getPurchaseOrderLineId(), 0);
			quantityMismatch |= line.getQuantity() > unInvoicedReceived;
			priceMismatch |= line.getUnitPrice().compareTo(poLine.getUnitPrice()) != 0
					|| !line.getCurrency().equals(poLine.getCurrency());
		}
		InvoiceStatus result;
		if (quantityMismatch && priceMismatch) {
			result = InvoiceStatus.QUANTITY_AND_PRICE_MISMATCH;
		} else if (quantityMismatch) {
			result = InvoiceStatus.QUANTITY_MISMATCH;
		} else if (priceMismatch) {
			result = InvoiceStatus.PRICE_MISMATCH;
		} else {
			result = InvoiceStatus.MATCHED;
		}
		Instant now = clock.instant();
		String previous = invoice.getStatus().name();
		invoice.recordMatch(result, result.name());
		InvoiceJpaEntity saved = invoices.saveAndFlush(invoice);
		AuditAction action = result == InvoiceStatus.MATCHED
				? AuditAction.INVOICE_MATCHED : AuditAction.INVOICE_MISMATCH;
		recordAudit(po.getRequisitionId(), "INVOICE", id, previous, result.name(),
				actor, action, now, "Three-way match result: " + result.name());
		return saved;
	}

	@Transactional
	public InvoiceJpaEntity approvePayment(UUID id, String actor) {
		InvoiceJpaEntity invoice = findInvoice(id);
		if (invoice.getStatus() != InvoiceStatus.MATCHED) {
			throw new DomainException("Only a successfully matched invoice can be approved for payment");
		}
		Instant now = clock.instant();
		invoice.approvePayment();
		InvoiceJpaEntity saved = invoices.saveAndFlush(invoice);
		PurchaseOrderJpaEntity po = findPurchaseOrder(invoice.getPurchaseOrderId());
		recordAudit(po.getRequisitionId(), "INVOICE", id, "MATCHED", "APPROVED_FOR_PAYMENT",
				actor, AuditAction.PAYMENT_APPROVED, now, "Invoice approved for payment");
		return saved;
	}

	@Transactional
	public PurchaseOrderJpaEntity closePurchaseOrder(UUID id, String actor) {
		PurchaseOrderJpaEntity po = findPurchaseOrder(id);
		if (po.getStatus() != PurchaseOrderStatus.FULLY_RECEIVED) {
			throw new DomainException("Only fully received purchase orders can be closed");
		}
		Map<UUID, Integer> received = receivedQuantities(id);
		Map<UUID, Integer> paid = new HashMap<>();
		for (InvoiceJpaEntity invoice : invoices.findAllByPurchaseOrderId(id)) {
			if (invoice.getStatus() == InvoiceStatus.APPROVED_FOR_PAYMENT) {
				for (InvoiceJpaEntity.LineValue line : invoice.getLines()) {
					paid.merge(line.getPurchaseOrderLineId(), line.getQuantity(), Math::addExact);
				}
			}
		}
		boolean allInvoiced = po.getLines().stream().allMatch(line ->
				received.getOrDefault(line.getSourceLineId(), 0)
						== paid.getOrDefault(line.getSourceLineId(), 0));
		if (!allInvoiced) {
			throw new DomainException("All received quantities must be invoiced and approved before closing");
		}
		Instant now = clock.instant();
		po.changeStatus(PurchaseOrderStatus.CLOSED, now);
		PurchaseOrderJpaEntity saved = purchaseOrders.saveAndFlush(po);
		recordAudit(po.getRequisitionId(), "PURCHASE_ORDER", id, "FULLY_RECEIVED", "CLOSED",
				actor, AuditAction.PO_CLOSED, now, "Purchase order closed");
		return saved;
	}

	@Transactional(readOnly = true)
	public InvoiceJpaEntity getInvoice(UUID id) { return findInvoice(id); }

	private PurchaseOrderJpaEntity findPurchaseOrder(UUID id) {
		return purchaseOrders.findById(id).orElseThrow(() -> new ResourceNotFoundException("Purchase order not found"));
	}

	private InvoiceJpaEntity findInvoice(UUID id) {
		return invoices.findById(id).orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
	}

	private static Map<UUID, PurchaseOrderJpaEntity.LineValue> linesById(PurchaseOrderJpaEntity po) {
		return po.getLines().stream().collect(Collectors.toMap(
				PurchaseOrderJpaEntity.LineValue::getSourceLineId, Function.identity()));
	}

	private Map<UUID, Integer> receivedQuantities(UUID poId) {
		Map<UUID, Integer> totals = new HashMap<>();
		for (GoodsReceiptJpaEntity receipt : goodsReceipts.findAllByPurchaseOrderId(poId)) {
			for (GoodsReceiptJpaEntity.LineValue line : receipt.getLines()) {
				totals.merge(line.getPurchaseOrderLineId(), line.getQuantity(), Math::addExact);
			}
		}
		return totals;
	}

	private void recordAudit(UUID requisitionId, String entityType, UUID entityId,
			String oldStatus, String newStatus, String actor, AuditAction action, Instant at, String details) {
		auditLogs.save(AuditLogJpaEntity.from(AuditLog.record(
				new com.chebh.p2p.domain.requisition.RequisitionId(requisitionId),
				entityType, entityId, oldStatus, newStatus, actor, action, at, details)));
	}
}
