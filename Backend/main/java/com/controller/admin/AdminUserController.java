package com.controller.admin;

import com.dto.response.ActivityLogsResponse;
import com.dto.response.AdminUsersResponse;
import com.dto.response.MessageResponse;
import com.service.AdminUserService;
import com.service.CurrentUserService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Admin: user accounts and activity logs (UC-20). */
@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminUserController {

    private final AdminUserService   adminUserService;
    private final CurrentUserService currentUser;

    public AdminUserController(AdminUserService adminUserService, CurrentUserService currentUser) {
        this.adminUserService = adminUserService;
        this.currentUser      = currentUser;
    }

    /** GET /api/admin/users — all non-admin users with summary counts */
    @GetMapping("/users")
    public AdminUsersResponse listUsers(Authentication auth) {
        currentUser.requireAdmin(auth);
        return adminUserService.listUsers();
    }

    /** DELETE /api/admin/users/{id} — permanently delete a non-admin account */
    @DeleteMapping("/users/{id}")
    public MessageResponse deleteUser(@PathVariable Integer id, Authentication auth) {
        currentUser.requireAdmin(auth);
        adminUserService.deleteUser(id);
        return MessageResponse.of("User deleted successfully");
    }

    /** GET /api/admin/logs?userId=&action= — activity log (both filters optional) */
    @GetMapping("/logs")
    public ActivityLogsResponse getLogs(@RequestParam(required = false) Integer userId,
                                        @RequestParam(required = false) String action,
                                        Authentication auth) {
        currentUser.requireAdmin(auth);
        return adminUserService.logs(userId, action);
    }
}
