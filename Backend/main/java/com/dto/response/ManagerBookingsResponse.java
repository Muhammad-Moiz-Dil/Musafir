package com.dto.response;

import java.util.List;

/** Response of GET /api/bookings/all (hotel manager view). */
public record ManagerBookingsResponse(
        List<BookingResponse> bookings,
        int  totalCount,
        long pendingCount
) {}
