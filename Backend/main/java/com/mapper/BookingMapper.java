package com.mapper;

import com.dto.response.BookingResponse;
import com.model.Booking;
import com.model.Hotel;
import com.model.RoomType;
import com.model.User;
import org.springframework.stereotype.Component;

import java.time.temporal.ChronoUnit;

/** Converts Booking entities (plus their related hotel / guest / room type) into BookingResponse DTOs. */
@Component
public class BookingMapper {

    public BookingResponse toResponse(Booking b, Hotel hotel, User guest, RoomType roomType) {
        long nights = ChronoUnit.DAYS.between(b.getCheckInDate(), b.getCheckOutDate());
        return new BookingResponse(
                b.getBookingId(),
                b.getHotelId(),
                b.getUserId(),
                b.getRoomTypeId(),
                hotel != null ? hotel.getHotelName() : null,
                hotel != null ? hotel.getImageUrl()  : null,
                guest != null ? guest.getFullName()  : null,
                guest != null ? guest.getEmail()     : null,
                roomType != null ? roomType.getTypeName() : null,
                b.getCheckInDate().toString(),
                b.getCheckOutDate().toString(),
                nights,
                b.getNumberOfGuests(),
                b.getTotalCost(),
                b.getBookingStatus(),
                b.getPaymentStatus(),
                b.getCreatedAt() != null ? b.getCreatedAt().toString() : null
        );
    }
}
