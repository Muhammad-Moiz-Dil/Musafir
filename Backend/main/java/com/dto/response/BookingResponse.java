package com.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.model.Booking;

import java.math.BigDecimal;

/** One booking row as shown in "My Bookings", the HM bookings page and the admin bookings page. */
public record BookingResponse(
        Integer bookingId,
        Integer hotelId,
        Integer userId,
        Integer roomTypeId,
        String  hotelName,
        String  imageUrl,
        String  guestName,
        String  guestEmail,
        @JsonInclude(JsonInclude.Include.NON_NULL) String roomTypeName,   // only present when the booking has a room type
        String  checkInDate,
        String  checkOutDate,
        long    nights,
        Integer numberOfGuests,
        BigDecimal totalCost,
        Booking.BookingStatus bookingStatus,
        Booking.PaymentStatus paymentStatus,
        String  createdAt
) {}
