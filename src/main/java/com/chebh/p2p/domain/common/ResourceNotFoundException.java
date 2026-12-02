package com.chebh.p2p.domain.common;

public class ResourceNotFoundException extends DomainException {

	private static final long serialVersionUID = 1L;

	public ResourceNotFoundException(String message) {
		super(message);
	}
}
