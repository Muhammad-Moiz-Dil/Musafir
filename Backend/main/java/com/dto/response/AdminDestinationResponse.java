package com.dto.response;

/** Destination as managed by the admin (includes inactive ones and editable fields). */
public record AdminDestinationResponse(
        Integer id, String name, String country, String city, String description, String imageUrl,
        double latitude, double longitude, double averageRating, int totalReviews, String searchKeywords,
        String altitude, String bestTime, String budgetLevel, boolean isActive, long guidelineCount
) {}
