package com.exceptionhandling;

import org.springframework.http.HttpStatus;

import java.util.Map;

/**
 * Field-level validation failure raised by the business layer.
 * Rendered as  HTTP <status>  {"message": "<message>", "errors": {field: reason}}.
 */
public class ValidationException extends RuntimeException {

    private final HttpStatus status;
    private final Map<String, String> errors;

    public ValidationException(HttpStatus status, String message, Map<String, String> errors) {
        super(message);
        this.status = status;
        this.errors = errors;
    }

    public HttpStatus getStatus()          { return status; }
    public Map<String, String> getErrors() { return errors; }
}
