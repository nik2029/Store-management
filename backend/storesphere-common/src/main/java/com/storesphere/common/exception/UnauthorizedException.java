package com.storesphere.common.exception;

import org.springframework.http.HttpStatus;

public class UnauthorizedException extends StoreSphereException {

    public UnauthorizedException(String errorCode, String message) {
        super(HttpStatus.UNAUTHORIZED, errorCode, "Unauthorized", message);
    }

    public UnauthorizedException(String message) {
        this("UNAUTHORIZED", message);
    }
}
