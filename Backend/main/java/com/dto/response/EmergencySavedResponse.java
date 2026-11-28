package com.dto.response;

/** Response of PUT /api/admin/emergency/{destId}. */
public record EmergencySavedResponse(String message, Integer destinationId, Integer emergencyId) {}
