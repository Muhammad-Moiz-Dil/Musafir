package com.controller;

import com.dto.request.SeasonalMonthRequest;
import com.dto.response.MessageResponse;
import com.dto.response.SeasonalDataResponse;
import com.exceptionhandling.ApiException;
import com.model.User;
import com.service.CurrentUserService;
import com.service.SeasonalInsightsService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Seasonal insights — presentation layer.
 * GET /api/seasonal-data/{destinationName}       — public monthly climate data
 * GET /api/seasonal-data/admin/{destinationId}   — admin: stored months
 * PUT /api/seasonal-data/admin/{destinationId}   — admin: upsert months
 */
@RestController
@RequestMapping("/api/seasonal-data")
@CrossOrigin(origins = "*")
public class SeasonalInsightsController {

    private final SeasonalInsightsService seasonalService;
    private final CurrentUserService      currentUser;

    public SeasonalInsightsController(SeasonalInsightsService seasonalService, CurrentUserService currentUser) {
        this.seasonalService = seasonalService;
        this.currentUser     = currentUser;
    }

    @GetMapping("/{destination}")
    public SeasonalDataResponse getSeasonalData(@PathVariable String destination) {
        return seasonalService.byDestinationName(destination);
    }

    @GetMapping("/admin/{destinationId}")
    public SeasonalDataResponse getSeasonalDataAdmin(@PathVariable Integer destinationId, Authentication auth) {
        requireAdmin(auth);
        return seasonalService.forAdmin(destinationId);
    }

    @PutMapping("/admin/{destinationId}")
    public MessageResponse saveSeasonalDataAdmin(@PathVariable Integer destinationId,
                                                 @RequestBody List<SeasonalMonthRequest> months,
                                                 Authentication auth) {
        requireAdmin(auth);
        seasonalService.save(destinationId, months);
        return MessageResponse.of("Seasonal data saved successfully");
    }

    private void requireAdmin(Authentication auth) {
        if (auth == null) throw ApiException.unauthorized("Unauthorized");
        currentUser.findWithRole(auth, User.UserType.Admin).orElseThrow(() -> ApiException.forbidden("Access denied"));
    }
}
