package com.dto.request;

/** One row of PUT /api/seasonal-data/admin/{destinationId} (values as text; invalid months are skipped). */
public record SeasonalMonthRequest(String month, String temperature, String rainfall, String averagePrice) {}
