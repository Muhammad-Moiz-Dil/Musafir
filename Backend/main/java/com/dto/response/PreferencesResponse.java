package com.dto.response;

/** The user's travel preferences (travelPreferences is a JSON array string). */
public record PreferencesResponse(String ageGroup, String travelPreferences) {}
