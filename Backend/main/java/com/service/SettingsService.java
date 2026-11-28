package com.service;

import com.dto.request.SettingUpdateRequest;
import com.dto.response.SettingResponse;
import com.exceptionhandling.ApiException;
import com.model.SystemSettings;
import com.repository.NotificationRepository;
import com.repository.SystemSettingsRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** System settings / feature flags (e.g. FEATURE_BOOKING, FEATURE_MAINTENANCE_MODE). */
@Service
public class SettingsService {

    private final SystemSettingsRepository settingsRepo;
    private final NotificationRepository   notificationRepo;

    public SettingsService(SystemSettingsRepository settingsRepo, NotificationRepository notificationRepo) {
        this.settingsRepo     = settingsRepo;
        this.notificationRepo = notificationRepo;
    }

    /** A feature is enabled when its setting is "true"; a missing setting counts as enabled. */
    public boolean isEnabled(String key) {
        return settingsRepo.findBySettingKey(key)
                .map(s -> "true".equalsIgnoreCase(s.getSettingValue()))
                .orElse(true);
    }

    public List<SettingResponse> all() {
        return settingsRepo.findAll().stream()
                .map(s -> new SettingResponse(s.getSettingId(), s.getSettingKey(), s.getSettingValue(),
                        s.getDescription() != null ? s.getDescription() : ""))
                .toList();
    }

    /** Updates existing settings by key and returns the keys that changed. Unknown keys are ignored. */
    public List<String> update(List<SettingUpdateRequest> updates) {
        if (updates == null || updates.isEmpty()) throw ApiException.badRequest("No settings provided");

        List<String> updated = new ArrayList<>();
        for (SettingUpdateRequest entry : updates) {
            String key   = entry.key()   != null ? entry.key().trim()   : null;
            String value = entry.value() != null ? entry.value().trim() : null;
            if (key == null || value == null) continue;

            Optional<SystemSettings> opt = settingsRepo.findBySettingKey(key);
            if (opt.isPresent()) {
                SystemSettings s = opt.get();
                s.setSettingValue(value);
                settingsRepo.save(s);
                updated.add(key);
            }
            // Unknown keys are silently ignored — settings are never created from the frontend
        }
        return updated;
    }

    /** Danger zone: permanently deletes every notification; returns how many were removed. */
    public long clearAllNotifications() {
        long count = notificationRepo.count();
        notificationRepo.deleteAll();
        return count;
    }
}
