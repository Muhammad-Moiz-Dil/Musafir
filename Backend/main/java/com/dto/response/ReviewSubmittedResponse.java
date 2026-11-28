package com.dto.response;

/** Response of review submission: {"message": "...", "verified": true|false}. */
public record ReviewSubmittedResponse(String message, boolean verified) {}
