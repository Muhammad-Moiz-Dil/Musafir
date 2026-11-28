package com.dto.response;

/** Minimal destination info for dropdowns (GET /api/guidelines/destinations). */
public record DestinationOption(Integer id, String name, String city) {}
