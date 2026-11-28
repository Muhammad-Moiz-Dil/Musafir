package com.dto.request;

/** One entry of PUT /api/admin/settings: {"key": "...", "value": "..."} (values are trimmed; unknown keys are ignored). */
public record SettingUpdateRequest(String key, String value) {}
