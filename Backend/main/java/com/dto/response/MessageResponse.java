package com.dto.response;

/** The common {"message": "..."} body used for confirmations and errors. */
public record MessageResponse(String message) {
    public static MessageResponse of(String message) { return new MessageResponse(message); }
}
