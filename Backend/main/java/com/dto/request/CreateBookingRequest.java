package com.dto.request;

/**
 * Body of POST /api/bookings.
 * Dates are kept as strings so the service can return the original
 * "Invalid date format. Use YYYY-MM-DD" message instead of a binding error.
 */
public record CreateBookingRequest(
        Integer hotelId,
        String  checkInDate,
        String  checkOutDate,
        Integer numberOfGuests,
        Integer roomTypeId
) {
    /** Number of guests defaults to 1 when omitted (original behaviour). */
    public int guestsOrDefault() { return numberOfGuests != null ? numberOfGuests : 1; }
}
