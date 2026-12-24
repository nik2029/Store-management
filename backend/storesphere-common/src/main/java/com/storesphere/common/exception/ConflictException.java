package com.storesphere.common.exception;

import org.springframework.http.HttpStatus;

public class ConflictException extends StoreSphereException {

    public ConflictException(String errorCode, String message) {
        super(HttpStatus.CONFLICT, errorCode, "Conflict", message);
    }
}
