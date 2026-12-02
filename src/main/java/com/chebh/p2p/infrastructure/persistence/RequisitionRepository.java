package com.chebh.p2p.infrastructure.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RequisitionRepository extends JpaRepository<RequisitionJpaEntity, UUID> {

	Page<RequisitionJpaEntity> findAllByRequesterIdOrderByCreatedAtDesc(
			String requesterId, Pageable pageable);

	Page<RequisitionJpaEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
