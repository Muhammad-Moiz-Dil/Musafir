package com.controller;

import com.dto.request.ChangePasswordRequest;
import com.dto.request.DeleteAccountRequest;
import com.dto.request.SavePreferencesRequest;
import com.dto.request.UpdateProfileRequest;
import com.dto.response.*;
import com.model.User;
import com.model.UserPreferences;
import com.service.ActivityLogService;
import com.service.ProfileService;
import com.service.RecommendationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** The logged-in user's own account — presentation layer. */
@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*")
public class ProfileController {

    private final ProfileService        profileService;
    private final RecommendationService recommendationService;
    private final ActivityLogService    logService;

    public ProfileController(ProfileService profileService, RecommendationService recommendationService,
                             ActivityLogService logService) {
        this.profileService        = profileService;
        this.recommendationService = recommendationService;
        this.logService            = logService;
    }

    private String currentEmail() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @GetMapping("/profile")
    public ProfileResponse getProfile() {
        return profileService.toResponse(profileService.getProfile(currentEmail()));
    }

    /** PUT /api/users/profile — a new JWT is returned when the email changed. */
    @PutMapping("/profile")
    public ProfileUpdateResponse updateProfile(@RequestBody UpdateProfileRequest req, HttpServletRequest request) {
        String oldEmail = currentEmail();
        User u = profileService.updateProfile(oldEmail, req);
        logService.log(u.getUserId(), "PROFILE_UPDATED", request);

        boolean emailChanged = !u.getEmail().equalsIgnoreCase(oldEmail);
        return new ProfileUpdateResponse("Profile updated successfully.", profileService.toResponse(u),
                emailChanged ? profileService.generateToken(u) : null,
                emailChanged ? u.getEmail() : null);
    }

    @PostMapping("/profile/avatar")
    public AvatarUploadResponse uploadAvatar(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        User u = profileService.getProfile(currentEmail());
        String url = profileService.uploadAvatar(u, file);
        logService.log(u.getUserId(), "AVATAR_UPDATED", request);
        return new AvatarUploadResponse("Avatar uploaded successfully.", url);
    }

    @PutMapping("/password")
    public MessageResponse changePassword(@RequestBody ChangePasswordRequest req, HttpServletRequest request) {
        profileService.changePassword(currentEmail(), req);
        logService.log(currentEmail(), "PASSWORD_CHANGED", request);
        return MessageResponse.of("Password changed successfully.");
    }

    @GetMapping("/preferences")
    public PreferencesResponse getPreferences() {
        User u = profileService.getProfile(currentEmail());
        UserPreferences p = profileService.getPreferences(u.getUserId());
        return new PreferencesResponse(
                p.getAgeGroup() != null ? p.getAgeGroup() : "18-25",
                p.getTravelPreferences() != null ? p.getTravelPreferences() : "[]");
    }

    @PutMapping("/preferences")
    public MessageResponse savePreferences(@RequestBody SavePreferencesRequest req, HttpServletRequest request) {
        User u = profileService.getProfile(currentEmail());
        profileService.savePreferences(u.getUserId(), req.ageGroup(), req.travelPreferences());
        logService.log(u.getUserId(), "PREFERENCES_UPDATED", request);
        return MessageResponse.of("Preferences saved successfully.");
    }

    @DeleteMapping("/account")
    public MessageResponse deleteAccount(@RequestBody DeleteAccountRequest req) {
        profileService.deleteAccount(currentEmail(), req.password());
        return MessageResponse.of("Your account has been permanently deleted.");
    }

    /** GET /api/users/recommendations?limit=5 — destinations matching the user's preferences */
    @GetMapping("/recommendations")
    public RecommendationResponse getRecommendations(@RequestParam(value = "limit", defaultValue = "5") int limit) {
        if (limit < 1 || limit > 20) limit = 5;
        User u = profileService.getProfile(currentEmail());
        return recommendationService.getRecommendations(profileService.getPreferences(u.getUserId()), limit);
    }

    /** GET /api/users/stats — dashboard counters */
    @GetMapping("/stats")
    public UserStatsResponse getStats() {
        return profileService.stats(profileService.getProfile(currentEmail()).getUserId());
    }
}
