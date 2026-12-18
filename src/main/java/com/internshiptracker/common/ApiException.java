package com.internshiptracker.common;

import org.springframework.http.HttpStatus;

/**
 * Base class for expected, domain-level failures. Each subclass maps to one HTTP status,
 * so services can stay free of web concerns while the handler still knows what to return.
 */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;

    protected ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
