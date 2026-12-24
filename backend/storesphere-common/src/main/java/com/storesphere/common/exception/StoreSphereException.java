package com.storesphere.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Base domain exception for StoreSphere services mapped uniformly to RFC 7807 Problem Details.
 */
public class StoreSphereException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;
    private final String title;

    public StoreSphereException(HttpStatus status, String errorCode, String title, String message) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
        this.title = title;
    }

    public StoreSphereException(HttpStatus status, String errorCode, String title, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.errorCode = errorCode;
        this.title = title;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getTitle() {
        return title;
    }
}
