package com.dto.request;

/** Body of POST /api/trips. Dates are optional, format YYYY-MM-DD. */
public record CreateTripRequest(String title, String startDate, String endDate) {}
