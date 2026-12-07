package com.kaamsetu.common;

import org.springframework.http.HttpStatus;

// Standard API error codes and their HTTP statuses.
public enum ErrorCode {

    VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED),
    FORBIDDEN(HttpStatus.FORBIDDEN),
    NOT_FOUND(HttpStatus.NOT_FOUND),
    PHONE_TAKEN(HttpStatus.CONFLICT),
    USER_BLOCKED(HttpStatus.FORBIDDEN),
    ALREADY_APPLIED(HttpStatus.CONFLICT),
    JOB_FULL(HttpStatus.CONFLICT),
    INVALID_STATE(HttpStatus.CONFLICT),
    INVALID_INVITE(HttpStatus.BAD_REQUEST),
    CONSENT_REQUIRED(HttpStatus.BAD_REQUEST);

    private final HttpStatus status;

    ErrorCode(HttpStatus status) {
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
