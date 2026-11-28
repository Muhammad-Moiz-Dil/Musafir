package com.dto.response;

/** {"message": "...", "deleted": n} for bulk-delete operations. */
public record DeletedCountResponse(String message, long deleted) {}
