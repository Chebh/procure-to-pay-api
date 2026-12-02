package com.chebh.p2p.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "app_settings")
public class AppSettingsJpaEntity {
	@Id
	private Integer id;
	@Column(name = "bootstrap_completed", nullable = false)
	private boolean bootstrapCompleted;
	protected AppSettingsJpaEntity() {}
	public boolean isBootstrapCompleted() { return bootstrapCompleted; }
	public void completeBootstrap() { bootstrapCompleted = true; }
}
