package com.dto.response;

/** Response of POST /api/auth/register. */
public record RegisterResponse(String message, UserSummary user) {}
