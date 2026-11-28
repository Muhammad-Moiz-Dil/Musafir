package com.dto.response;

import java.math.BigDecimal;

/** Item of GET /api/hotels/my (hotel manager's own hotels). */
public record ManagerHotelResponse(
        Integer id, String name, Integer destinationId, String destinationName,
        String address, String contactNumber, String email, Integer stars,
        BigDecimal pricePerNight, Integer totalRooms, Integer availableRooms,
        String amenities, String imageUrl, String description,
        BigDecimal averageRating, int totalReviews, Boolean isActive
) {}
