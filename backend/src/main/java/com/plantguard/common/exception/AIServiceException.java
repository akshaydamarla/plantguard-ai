package com.plantguard.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when communicating with the external AI microservice fails, times out, or returns an invalid payload.
 */
public class AIServiceException extends RuntimeException {

    private final HttpStatus status;

    public AIServiceException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public AIServiceException(String message, HttpStatus status, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
