package com.dto.response;

import java.math.BigDecimal;
import java.util.List;

/** Response of GET /api/admin/statistics (UC-19 analytics). */
public record StatisticsResponse(
        boolean hasData,
        int totalUsers,
        long totalTourists,
        long totalHMs,
        int totalBookings,
        BigDecimal totalRevenue,
        int newUsersInRange,
        List<TopDestination> topDestinations,
        List<MonthlyStat> monthly
) {
    /** pct = share of the busiest destination's booking count (0–100). */
    public record TopDestination(Integer destinationId, String name, long count, int pct) {}

    public record MonthlyStat(String month, long bookings, BigDecimal revenue, long users) {}
}
