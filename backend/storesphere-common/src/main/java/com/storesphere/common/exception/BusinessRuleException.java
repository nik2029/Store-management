package com.storesphere.common.exception;

import org.springframework.http.HttpStatus;

public class BusinessRuleException extends StoreSphereException {

    public BusinessRuleException(String errorCode, String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, errorCode, "Business Rule Violation", message);
    }
}
