package com.chebh.p2p.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppSettingsRepository extends JpaRepository<AppSettingsJpaEntity, Integer> {
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from AppSettingsJpaEntity s where s.id = :id")
	AppSettingsJpaEntity lockById(@Param("id") Integer id);
}
