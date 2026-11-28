package com.controller.admin;

import com.dto.request.SettingUpdateRequest;
import com.dto.response.DeletedCountResponse;
import com.dto.response.SettingResponse;
import com.dto.response.SettingsUpdatedResponse;
import com.service.AdminUserService;
import com.service.CurrentUserService;
import com.service.SettingsService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Admin: system settings / feature flags and the maintenance "danger zone". */
@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminSettingsController {

    private final SettingsService    settingsService;
    private final AdminUserService   adminUserService;
    private final CurrentUserService currentUser;

    public AdminSettingsController(SettingsService settingsService, AdminUserService adminUserService,
                                   CurrentUserService currentUser) {
        this.settingsService  = settingsService;
        this.adminUserService = adminUserService;
        this.currentUser      = currentUser;
    }

    @GetMapping("/settings")
    public List<SettingResponse> getSettings(Authentication auth) {
        currentUser.requireAdmin(auth);
        return settingsService.all();
    }

    /** PUT /api/admin/settings — body: [{"key":"BASE_TRAVEL_COST_PER_DAY","value":"6000"}, ...] */
    @PutMapping("/settings")
    public SettingsUpdatedResponse updateSettings(@RequestBody List<SettingUpdateRequest> updates, Authentication auth) {
        currentUser.requireAdmin(auth);
        return new SettingsUpdatedResponse("Settings updated", settingsService.update(updates));
    }

    /** DELETE /api/admin/notifications/clear — permanently deletes all notifications */
    @DeleteMapping("/notifications/clear")
    public DeletedCountResponse clearAllNotifications(Authentication auth) {
        currentUser.requireAdmin(auth);
        return new DeletedCountResponse("All notifications cleared", settingsService.clearAllNotifications());
    }

    /** DELETE /api/admin/logs/purge — deletes activity logs older than 90 days */
    @DeleteMapping("/logs/purge")
    public DeletedCountResponse purgeOldLogs(Authentication auth) {
        currentUser.requireAdmin(auth);
        return new DeletedCountResponse("Old logs purged", adminUserService.purgeOldLogs());
    }
}
