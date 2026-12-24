package com.storesphere.common.exception;

import org.springframework.http.HttpStatus;

public class ForbiddenException extends StoreSphereException {

    public ForbiddenException(String errorCode, String message) {
        super(HttpStatus.FORBIDDEN, errorCode, "Forbidden", message);
    }

    public ForbiddenException(String message) {
        this("FORBIDDEN", message);
    }
}
