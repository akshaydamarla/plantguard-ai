package com.plantguard.common.exception;

/**
 * Thrown when a request is structurally valid JSON but violates domain rules or entity relationships.
 */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
