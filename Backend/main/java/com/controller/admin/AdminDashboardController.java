package com.controller.admin;

import com.dto.response.StatisticsResponse;
import com.service.AdminStatisticsService;
import com.service.CurrentUserService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Admin analytics (UC-19). */
@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminDashboardController {

    private final AdminStatisticsService statisticsService;
    private final CurrentUserService     currentUser;

    public AdminDashboardController(AdminStatisticsService statisticsService, CurrentUserService currentUser) {
        this.statisticsService = statisticsService;
        this.currentUser       = currentUser;
    }

    /** GET /api/admin/statistics?startDate=YYYY-MM-DD&endDate=YYYY-MM-DD (both optional) */
    @GetMapping("/statistics")
    public StatisticsResponse getStatistics(@RequestParam(required = false) String startDate,
                                            @RequestParam(required = false) String endDate,
                                            Authentication auth) {
        currentUser.requireAdmin(auth);
        return statisticsService.statistics(startDate, endDate);
    }
}
