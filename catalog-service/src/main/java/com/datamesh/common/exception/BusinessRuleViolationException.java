package com.datamesh.common.exception;

/**
 * Raised when an operation violates a domain invariant (e.g. publishing a
 * dataset that has failed mandatory quality checks, or a lineage edge that
 * would introduce a cycle).
 */
public class BusinessRuleViolationException extends RuntimeException {

    public BusinessRuleViolationException(String message) {
        super(message);
    }
}
