package com.dto.response;

import java.math.BigDecimal;

/** Item of GET /api/hotels (tourist hotel listing). Ratings are computed live from reviews. */
public record HotelSummaryResponse(
        Integer id, String name, Integer destinationId, String destinationName,
        Integer stars, BigDecimal pricePerNight, Integer availableRooms, Integer totalRooms,
        String amenities, String imageUrl, String description, String contactNumber,
        BigDecimal averageRating, int totalReviews
) {}
