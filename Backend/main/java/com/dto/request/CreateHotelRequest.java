package com.dto.request;

/**
 * Body of POST /api/hotels (admin creates a hotel listing).
 * Numeric fields are received as text so the service can reply with the original
 * "Invalid numeric value provided" message instead of a JSON binding error.
 * (JSON numbers are accepted too — Jackson converts them to text.)
 */
public record CreateHotelRequest(
        String hotelName,
        String destinationId,
        String managerId,
        String pricePerNight,
        String totalRooms,
        String availableRooms,
        String starRating,
        String address,
        String contactNumber,
        String email,
        String description,
        String amenities
) {}
