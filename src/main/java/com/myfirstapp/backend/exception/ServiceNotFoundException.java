package com.myfirstapp.backend.exception;

public class ServiceNotFoundException extends RuntimeException {

    public ServiceNotFoundException(String slug) {
        super("No service found for slug '" + slug + "'.");
    }
}
