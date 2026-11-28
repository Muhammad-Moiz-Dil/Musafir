package com.dto.response;

/** Response of the login endpoints: the JWT plus who logged in. */
public record LoginResponse(String token, UserSummary user) {}
