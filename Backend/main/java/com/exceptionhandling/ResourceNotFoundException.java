package com.exceptionhandling;

/**
 * "Not found" for endpoints that historically answered with an empty 404 body
 * (no JSON). Rendered by GlobalExceptionHandler as a bare 404.
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException() { super("Not found"); }
}
