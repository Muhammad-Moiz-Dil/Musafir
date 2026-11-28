package com.dto.response;

import java.util.List;

/** Response of GET /api/emergency/{destinationId}: contacts (with national fallbacks) + safety guidelines. */
public record EmergencyInfoResponse(
        Integer destinationId, String destinationName, String city,
        Contacts contacts, List<Guideline> guidelines
) {
    public record Contacts(boolean available, String policeNumber, String ambulanceNumber, String fireService,
                           String touristHelpline, String nearestHospital, String embassyContact, String covidRules) {}

    public record Guideline(String title, String content, String category) {}
}
