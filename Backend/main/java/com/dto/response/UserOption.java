package com.dto.response;

/** Minimal user info for dropdowns (e.g. GET /api/hotels/managers). */
public record UserOption(Integer id, String fullName, String email) {}
