package com.dto.response;

/** Item of GET /api/destinations/search (includes coordinates for the map). */
public record DestinationSearchResult(
        Integer id, String name, String city, String description, String imageUrl,
        double averageRating, int totalReviews, Double lat, Double lng
) {}
