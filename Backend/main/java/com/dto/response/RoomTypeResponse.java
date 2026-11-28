package com.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;

/** A room type as returned by /api/rooms endpoints. hotelName is only included on HM endpoints. */
public record RoomTypeResponse(
        Integer roomTypeId, Integer hotelId, String typeName, Integer capacity,
        BigDecimal pricePerNight, Integer totalRooms, Integer availableRooms,
        String amenities, String description, String imageUrl, Boolean isActive,
        @JsonInclude(JsonInclude.Include.NON_NULL) String hotelName
) {}
