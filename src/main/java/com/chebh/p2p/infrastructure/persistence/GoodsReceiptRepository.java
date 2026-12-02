package com.chebh.p2p.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface GoodsReceiptRepository extends JpaRepository<GoodsReceiptJpaEntity, UUID> {
	List<GoodsReceiptJpaEntity> findAllByPurchaseOrderId(UUID purchaseOrderId);
}
