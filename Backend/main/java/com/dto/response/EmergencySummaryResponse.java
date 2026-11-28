package com.dto.response;

/** Item of GET /api/emergency: one destination with its key emergency numbers. */
public record EmergencySummaryResponse(
        Integer destinationId, String destinationName, String city, String imageUrl, boolean available,
        String policeNumber, String ambulanceNumber, String touristHelpline, String nearestHospital
) {}
