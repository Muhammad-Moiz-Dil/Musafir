package com.exceptionhandling;

import org.springframework.http.HttpStatus;

/**
 * Thrown by the business layer when a request cannot be fulfilled.
 * GlobalExceptionHandler turns it into  HTTP <status>  {"message": "<message>"},
 * so services never need to know about ResponseEntity (presentation concern).
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() { return status; }

    // ── Convenience factories (keep call sites short and readable) ──
    public static ApiException badRequest(String message)   { return new ApiException(HttpStatus.BAD_REQUEST, message); }
    public static ApiException unauthorized(String message) { return new ApiException(HttpStatus.UNAUTHORIZED, message); }
    public static ApiException forbidden(String message)    { return new ApiException(HttpStatus.FORBIDDEN, message); }
    public static ApiException notFound(String message)     { return new ApiException(HttpStatus.NOT_FOUND, message); }
    public static ApiException conflict(String message)     { return new ApiException(HttpStatus.CONFLICT, message); }
    public static ApiException unavailable(String message)  { return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, message); }
    public static ApiException serverError(String message)  { return new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, message); }

    /** 401 with an empty body (endpoints that historically sent no JSON). */
    public static ApiException unauthorizedNoBody()          { return new ApiException(HttpStatus.UNAUTHORIZED, null); }
}
