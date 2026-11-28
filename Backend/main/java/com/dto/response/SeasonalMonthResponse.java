package com.dto.response;

import java.math.BigDecimal;

/** One month of climate data for a destination. */
public record SeasonalMonthResponse(Integer month, String monthName, BigDecimal temperature, BigDecimal rainfall) {}
