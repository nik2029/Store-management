package com.storesphere.common.exception;

import org.springframework.http.HttpStatus;

public class BadRequestException extends StoreSphereException {

    public BadRequestException(String errorCode, String message) {
        super(HttpStatus.BAD_REQUEST, errorCode, "Bad Request", message);
    }

    public BadRequestException(String message) {
        this("BAD_REQUEST", message);
    }
}
