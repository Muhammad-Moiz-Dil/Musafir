package com.controller;

import com.dto.request.SubmitReviewRequest;
import com.dto.response.DestinationReviewResponse;
import com.dto.response.MyDestinationReviewResponse;
import com.dto.response.ReviewSubmittedResponse;
import com.model.User;
import com.service.ActivityLogService;
import com.service.CurrentUserService;
import com.service.ReviewService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Destination reviews — presentation layer.
 * POST /api/reviews                      — submit {destinationId, rating, reviewText?}
 * GET  /api/reviews/destination/{destId} — public reviews of a destination
 * GET  /api/reviews/mine                 — the current user's reviews
 */
@RestController
@RequestMapping("/api/reviews")
@CrossOrigin(origins = "*")
public class ReviewController {

    private final ReviewService      reviewService;
    private final CurrentUserService currentUser;
    private final ActivityLogService logService;

    public ReviewController(ReviewService reviewService, CurrentUserService currentUser, ActivityLogService logService) {
        this.reviewService = reviewService;
        this.currentUser   = currentUser;
        this.logService    = logService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewSubmittedResponse submitReview(@RequestBody SubmitReviewRequest body, HttpServletRequest request) {
        reviewService.ensureReviewsEnabled();
        User user = user();
        ReviewSubmittedResponse result = reviewService.submit(user, body);
        logService.log(user.getUserId(), "REVIEW_SUBMITTED", request);
        return result;
    }

    @GetMapping("/destination/{destId}")
    public List<DestinationReviewResponse> getByDestination(@PathVariable Integer destId) {
        return reviewService.forDestination(destId);
    }

    @GetMapping("/mine")
    public List<MyDestinationReviewResponse> getMyReviews() {
        return reviewService.ofUser(user().getUserId());
    }

    private User user() {
        return currentUser.fromContext().orElseThrow(() -> new RuntimeException("User not found"));
    }
}
