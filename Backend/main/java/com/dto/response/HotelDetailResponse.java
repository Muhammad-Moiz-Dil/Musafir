package com.dto.response;

import java.math.BigDecimal;
import java.util.List;

/** Response of GET /api/hotels/{id}: hotel details plus its active room types. */
public record HotelDetailResponse(
        Integer id, String name, Integer destinationId, String destinationName,
        String address, String contactNumber, String email, Integer stars,
        BigDecimal pricePerNight, Integer availableRooms, Integer totalRooms,
        String amenities, String imageUrl, String description,
        BigDecimal averageRating, int totalReviews,
        List<RoomSummary> roomTypes
) {
    /** Room type as embedded in the hotel detail view. */
    public record RoomSummary(Integer roomTypeId, String typeName, Integer capacity, BigDecimal pricePerNight,
                              Integer totalRooms, Integer availableRooms, String amenities,
                              String description, String imageUrl) {}
}
