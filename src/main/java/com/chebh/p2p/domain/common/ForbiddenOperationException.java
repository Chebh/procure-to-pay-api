package com.chebh.p2p.domain.common;

public class ForbiddenOperationException extends DomainException {

	private static final long serialVersionUID = 1L;

	public ForbiddenOperationException(String message) {
		super(message);
	}
}
