package com.chebh.p2p.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrderJpaEntity, UUID> {
	Optional<PurchaseOrderJpaEntity> findByRequisitionId(UUID requisitionId);
}
