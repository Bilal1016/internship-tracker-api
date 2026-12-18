package com.internshiptracker.common;

import org.springframework.http.HttpStatus;

/**
 * The request is well-formed but breaks a business rule (e.g. an invalid status transition).
 */
public class BusinessRuleException extends ApiException {

    public BusinessRuleException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, message);
    }
}
