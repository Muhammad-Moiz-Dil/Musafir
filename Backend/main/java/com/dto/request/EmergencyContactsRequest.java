package com.dto.request;

/** Body of PUT /api/admin/emergency/{destId}. Only non-null fields are updated (values are trimmed). */
public record EmergencyContactsRequest(
        String policeNumber, String ambulanceNumber, String fireServiceNumber, String touristHelpline,
        String nearestHospital, String embassyContact, String covidRules
) {}
