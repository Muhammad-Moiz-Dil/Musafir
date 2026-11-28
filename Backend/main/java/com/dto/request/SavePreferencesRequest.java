package com.dto.request;

/** Body of PUT /api/users/preferences. travelPreferences is a JSON array string, e.g. ["Mountains","Adventure"]. */
public record SavePreferencesRequest(String ageGroup, String travelPreferences) {}
