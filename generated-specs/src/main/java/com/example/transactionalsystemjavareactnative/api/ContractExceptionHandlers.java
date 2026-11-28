package com.example.transactionalsystemjavareactnative.api;

import com.example.transactionalsystemjavareactnative.domain.DomainValidationException;
import com.example.transactionalsystemjavareactnative.runtime.AccountService;
import com.example.transactionalsystemjavareactnative.runtime.Contracts;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * The features' rules as HTTP, in the service's error style (Problems, api.errors): a domain rule is 422 DOMAIN_RULE,
 * a broken field rule 422 VALIDATION with the fields, a missing role 403, a taken email 409.
 */
@RestControllerAdvice
public class ContractExceptionHandlers {
    /** An error response in the service's style (RFC 9457 problem, or the 3.x { detail, errors }). */
    public static ResponseEntity<Object> problem(HttpServletRequest request, int status, String detail, String code, Object errors) {
        return ResponseEntity.status(status).contentType(MediaType.parseMediaType(Problems.contentType()))
            .body(Problems.body(status, detail, code, request.getRequestURI(), request.getHeader("traceparent"), errors));
    }

    @ExceptionHandler(DomainValidationException.class)
    public ResponseEntity<Object> invalid(DomainValidationException e, HttpServletRequest request) {
        return problem(request, 422, String.valueOf(e.getMessage()), "DOMAIN_RULE", null);
    }

    @ExceptionHandler(Contracts.FieldValidationException.class)
    public ResponseEntity<Object> invalidFields(Contracts.FieldValidationException e, HttpServletRequest request) {
        return problem(request, 422, String.valueOf(e.getMessage()), "VALIDATION", e.errors());
    }

    @ExceptionHandler(Contracts.ForbiddenException.class)
    public ResponseEntity<Object> forbidden(Contracts.ForbiddenException e, HttpServletRequest request) {
        return problem(request, 403, String.valueOf(e.getMessage()), "FORBIDDEN", null);
    }

    /** Another owner's aggregate (BOLA): not found, so its existence is not revealed. */
    @ExceptionHandler(Contracts.NotFoundException.class)
    public ResponseEntity<Object> notFound(Contracts.NotFoundException e, HttpServletRequest request) {
        return problem(request, 404, String.valueOf(e.getMessage()), "NOT_FOUND", null);
    }

    @ExceptionHandler(AccountService.ConflictException.class)
    public ResponseEntity<Object> conflict(AccountService.ConflictException e, HttpServletRequest request) {
        return problem(request, 409, String.valueOf(e.getMessage()), "CONFLICT", null);
    }
}
