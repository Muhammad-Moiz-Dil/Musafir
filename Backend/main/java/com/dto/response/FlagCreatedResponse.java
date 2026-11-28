package com.dto.response;

/** Response of POST /api/admin/flag. */
public record FlagCreatedResponse(String message, Integer flagId) {}
