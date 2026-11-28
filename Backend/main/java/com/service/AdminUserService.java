package com.service;

import com.dto.response.ActivityLogsResponse;
import com.dto.response.AdminUsersResponse;
import com.exceptionhandling.ApiException;
import com.model.ActivityLog;
import com.model.Hotel;
import com.model.User;
import com.repository.ActivityLogRepository;
import com.repository.HotelRepository;
import com.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/** Admin user management and activity-log browsing (UC-20). */
@Service
public class AdminUserService {

    private final UserRepository        userRepo;
    private final HotelRepository       hotelRepo;
    private final ActivityLogRepository logRepo;

    public AdminUserService(UserRepository userRepo, HotelRepository hotelRepo, ActivityLogRepository logRepo) {
        this.userRepo  = userRepo;
        this.hotelRepo = hotelRepo;
        this.logRepo   = logRepo;
    }

    /** All non-admin users, newest first, with tourist / manager / new-this-month counts. */
    public AdminUsersResponse listUsers() {
        LocalDateTime monthStart = LocalDateTime.now().toLocalDate().withDayOfMonth(1).atStartOfDay();
        long tourists = 0, hms = 0, newThisMonth = 0;
        List<AdminUsersResponse.Row> rows = new ArrayList<>();

        for (User u : userRepo.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))) {
            if (u.getUserType() == User.UserType.Admin) continue;
            if (u.getUserType() == User.UserType.Tourist)      tourists++;
            if (u.getUserType() == User.UserType.HotelManager) hms++;
            if (u.getCreatedAt() != null && !u.getCreatedAt().isBefore(monthStart)) newThisMonth++;

            rows.add(new AdminUsersResponse.Row(u.getUserId(), u.getFullName(), u.getEmail(), u.getUserType().name(),
                    u.getPhoneNumber() != null ? u.getPhoneNumber() : "—",
                    Boolean.TRUE.equals(u.getIsActive()),
                    u.getCreatedAt() != null ? u.getCreatedAt().toString() : null));
        }
        return new AdminUsersResponse(rows, rows.size(), tourists, hms, newThisMonth);
    }

    /**
     * Permanently deletes a non-admin account. A hotel manager's hotels are unassigned first
     * so tourists stop seeing them; everything else is removed by the database (ON DELETE CASCADE).
     */
    public void deleteUser(Integer id) {
        User target = userRepo.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
        if (target.getUserType() == User.UserType.Admin) throw ApiException.forbidden("Cannot delete an admin account");

        if (target.getUserType() == User.UserType.HotelManager) {
            List<Hotel> managedHotels = hotelRepo.findByManagerId(id);
            managedHotels.forEach(h -> h.setManagerId(null));
            hotelRepo.saveAll(managedHotels);
        }
        userRepo.deleteById(id);
    }

    /** Up to 100 latest log entries (or all entries of a user / action filter) with user names. */
    public ActivityLogsResponse logs(Integer userId, String action) {
        boolean hasAction = action != null && !action.isBlank();
        List<ActivityLog> logs;
        if (userId != null && hasAction) logs = logRepo.findByUserIdAndActionContainingIgnoreCaseOrderByCreatedAtDesc(userId, action.trim());
        else if (userId != null)         logs = logRepo.findByUserIdOrderByCreatedAtDesc(userId);
        else if (hasAction)              logs = logRepo.findByActionContainingIgnoreCaseOrderByCreatedAtDesc(action.trim());
        else                             logs = logRepo.findTop100ByOrderByCreatedAtDesc();

        // userId → name, looked up once per user
        Map<Integer, String> nameCache = new HashMap<>();
        for (ActivityLog lg : logs) {
            if (lg.getUserId() != null && !nameCache.containsKey(lg.getUserId())) {
                userRepo.findById(lg.getUserId()).ifPresent(u -> nameCache.put(lg.getUserId(), u.getFullName()));
            }
        }

        List<ActivityLogsResponse.Row> rows = logs.stream().map(lg -> new ActivityLogsResponse.Row(
                lg.getLogId(), lg.getUserId(),
                lg.getUserId() != null ? nameCache.getOrDefault(lg.getUserId(), "Unknown") : "—",
                lg.getAction(),
                lg.getIpAddress() != null ? lg.getIpAddress() : "—",
                lg.getCreatedAt() != null ? lg.getCreatedAt().toString() : null
        )).toList();
        return new ActivityLogsResponse(rows, rows.size());
    }

    /** Deletes activity log entries older than 90 days; returns how many were removed. */
    @Transactional
    public int purgeOldLogs() {
        return logRepo.deleteByCreatedAtBefore(LocalDateTime.now().minusDays(90));
    }
}
