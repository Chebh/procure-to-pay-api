package com.chebh.p2p.api.requisition;

import com.chebh.p2p.api.requisition.dto.ApiErrorResponse;
import com.chebh.p2p.domain.common.DomainException;
import com.chebh.p2p.domain.common.ForbiddenOperationException;
import com.chebh.p2p.domain.common.ResourceNotFoundException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<ApiErrorResponse> notFound(ResourceNotFoundException exception) {
		return response(HttpStatus.NOT_FOUND, "not_found", exception.getMessage());
	}

	@ExceptionHandler(ForbiddenOperationException.class)
	public ResponseEntity<ApiErrorResponse> forbidden(ForbiddenOperationException exception) {
		return response(HttpStatus.FORBIDDEN, "forbidden", exception.getMessage());
	}

	@ExceptionHandler(DomainException.class)
	public ResponseEntity<ApiErrorResponse> domainError(DomainException exception) {
		return response(HttpStatus.BAD_REQUEST, "invalid_request", exception.getMessage());
	}

	@ExceptionHandler(OptimisticLockingFailureException.class)
	public ResponseEntity<ApiErrorResponse> optimisticLock(OptimisticLockingFailureException exception) {
		return response(HttpStatus.CONFLICT, "conflict",
				"This document was changed by another user. Refresh and try again.");
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiErrorResponse> validation(MethodArgumentNotValidException exception) {
		String message = exception.getBindingResult().getFieldErrors().stream()
				.findFirst()
				.map(error -> error.getField() + ": " + error.getDefaultMessage())
				.orElse("Request validation failed");
		return response(HttpStatus.BAD_REQUEST, "validation_failed", message);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ApiErrorResponse> constraintViolation(ConstraintViolationException exception) {
		return response(HttpStatus.BAD_REQUEST, "validation_failed", "Request parameters are invalid");
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiErrorResponse> unreadable(HttpMessageNotReadableException exception) {
		return response(HttpStatus.BAD_REQUEST, "invalid_request", "Request body is missing or malformed");
	}

	private static ResponseEntity<ApiErrorResponse> response(
			HttpStatus status, String error, String message) {
		return ResponseEntity.status(status).body(ApiErrorResponse.of(error, message));
	}
}
