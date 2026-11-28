package com.controller.admin;

import com.dto.request.FlagRequest;
import com.dto.response.*;
import com.service.CurrentUserService;
import com.service.ModerationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Admin: review moderation and flagged content (UC-21). */
@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminModerationController {

    private final ModerationService  moderationService;
    private final CurrentUserService currentUser;

    public AdminModerationController(ModerationService moderationService, CurrentUserService currentUser) {
        this.moderationService = moderationService;
        this.currentUser       = currentUser;
    }

    /** GET /api/admin/reviews — destination + hotel reviews, newest first */
    @GetMapping("/reviews")
    public AdminReviewsResponse getAllReviews(Authentication auth) {
        currentUser.requireAdmin(auth);
        return moderationService.allReviews();
    }

    /** POST /api/admin/flag — {contentType: LOG|REVIEW|HOTEL_REVIEW, contentId, reason?} */
    @PostMapping("/flag")
    @ResponseStatus(HttpStatus.CREATED)
    public FlagCreatedResponse flagContent(@RequestBody FlagRequest body, Authentication auth) {
        currentUser.requireAdmin(auth);
        return moderationService.flag(auth.getName(), body);
    }

    /** GET /api/admin/flags/count — pending flags (sidebar badge) */
    @GetMapping("/flags/count")
    public CountResponse getFlagsCount(Authentication auth) {
        currentUser.requireAdmin(auth);
        return new CountResponse(moderationService.pendingCount());
    }

    /** GET /api/admin/flags — pending flags with content previews */
    @GetMapping("/flags")
    public FlagsResponse getFlags(Authentication auth) {
        currentUser.requireAdmin(auth);
        return moderationService.pendingFlags();
    }

    /** PUT /api/admin/flags/{id}/dismiss — content stays, flag dismissed */
    @PutMapping("/flags/{id}/dismiss")
    public MessageResponse dismissFlag(@PathVariable Integer id, Authentication auth) {
        currentUser.requireAdmin(auth);
        moderationService.dismiss(id, auth.getName());
        return MessageResponse.of("Flag dismissed");
    }

    /** PUT /api/admin/flags/{id}/resolve — flag resolved, content preserved */
    @PutMapping("/flags/{id}/resolve")
    public MessageResponse resolveFlag(@PathVariable Integer id, Authentication auth) {
        currentUser.requireAdmin(auth);
        moderationService.resolve(id, auth.getName());
        return MessageResponse.of("Flag resolved — content preserved");
    }

    /** DELETE /api/admin/reviews/{id} — remove a destination review (resolves its open flags) */
    @DeleteMapping("/reviews/{id}")
    public MessageResponse deleteReview(@PathVariable Integer id, Authentication auth) {
        currentUser.requireAdmin(auth);
        moderationService.deleteReview(id);
        return MessageResponse.of("Review deleted");
    }

    /** DELETE /api/admin/hotel-reviews/{id} — remove a hotel review (resolves its open flags) */
    @DeleteMapping("/hotel-reviews/{id}")
    public MessageResponse deleteHotelReview(@PathVariable Integer id, Authentication auth) {
        currentUser.requireAdmin(auth);
        moderationService.deleteHotelReview(id);
        return MessageResponse.of("Hotel review deleted");
    }
}
