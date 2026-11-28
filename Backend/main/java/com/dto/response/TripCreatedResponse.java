package com.dto.response;

/** Response of POST /api/trips. */
public record TripCreatedResponse(String message, Integer tripId) {}
