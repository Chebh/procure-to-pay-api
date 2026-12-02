package com.chebh.p2p.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<InvoiceJpaEntity, UUID> {
	Optional<InvoiceJpaEntity> findByPurchaseOrderIdAndInvoiceNumber(UUID purchaseOrderId, String invoiceNumber);
	List<InvoiceJpaEntity> findAllByPurchaseOrderId(UUID purchaseOrderId);
}
