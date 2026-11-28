package com.dto.request;

/** Body of POST /api/admin/flag: contentType = LOG | REVIEW | HOTEL_REVIEW. */
public record FlagRequest(String contentType, String contentId, String reason) {}
