package com.dto.response;

import com.model.Booking;

import java.math.BigDecimal;

/** Response of POST /api/bookings. */
public record BookingCreatedResponse(
        Integer bookingId,
        String  hotelName,
        String  roomTypeName,
        String  checkInDate,
        String  checkOutDate,
        long    nights,
        BigDecimal totalCost,
        Booking.BookingStatus bookingStatus,
        String  message
) {}
