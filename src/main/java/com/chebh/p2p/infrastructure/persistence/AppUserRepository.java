package com.chebh.p2p.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppUserRepository extends JpaRepository<AppUserJpaEntity, UUID> {
	Optional<AppUserJpaEntity> findByUsernameIgnoreCase(String username);
	boolean existsByUsernameIgnoreCase(String username);
	boolean existsByRole(String role);
	List<AppUserJpaEntity> findAllByOrderByUsernameAsc();
}
