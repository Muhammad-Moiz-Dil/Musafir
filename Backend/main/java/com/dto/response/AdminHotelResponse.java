package com.dto.response;

import java.math.BigDecimal;

/** Item of GET /api/hotels/admin/all (all hotels incl. inactive, with manager name). */
public record AdminHotelResponse(
        Integer id, String name, Integer destinationId, String destinationName,
        String address, String contactNumber, String email, Integer stars,
        BigDecimal pricePerNight, Integer totalRooms, Integer availableRooms,
        String amenities, String imageUrl, String description,
        BigDecimal averageRating, int totalReviews, Boolean isActive,
        Integer managerId, String managerName
) {}
