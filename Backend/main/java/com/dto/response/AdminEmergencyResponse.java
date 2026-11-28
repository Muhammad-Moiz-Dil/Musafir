package com.dto.response;

/** Emergency contacts of one destination as edited by the admin (empty strings when not set). */
public record AdminEmergencyResponse(
        Integer destinationId, String destinationName,
        String policeNumber, String ambulanceNumber, String fireServiceNumber, String touristHelpline,
        String nearestHospital, String embassyContact, String covidRules
) {}
