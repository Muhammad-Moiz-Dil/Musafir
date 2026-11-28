package com.dto.response;

/** A system setting (feature flag or configuration value). */
public record SettingResponse(Integer id, String key, String value, String description) {}
