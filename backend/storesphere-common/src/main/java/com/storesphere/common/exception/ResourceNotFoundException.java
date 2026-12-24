package com.storesphere.common.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends StoreSphereException {

    public ResourceNotFoundException(String errorCode, String message) {
        super(HttpStatus.NOT_FOUND, errorCode, "Resource Not Found", message);
    }

    public static ResourceNotFoundException of(String resourceName, Object identifier) {
        return new ResourceNotFoundException(
                "RESOURCE_NOT_FOUND",
                resourceName + " with identifier '" + identifier + "' was not found."
        );
    }
}
