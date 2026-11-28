package com.dto.response;

/** Response of GET /api/destinations/{id}. */
public record DestinationDetailResponse(
        Integer id, String name, String city, String description, String imageUrl,
        double averageRating, int totalReviews, String altitude, String bestTime, String budgetLevel
) {}
