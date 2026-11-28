package com.dto.response;

import java.util.List;

/** Response of PUT /api/admin/settings: the keys that were actually updated. */
public record SettingsUpdatedResponse(String message, List<String> updated) {}
