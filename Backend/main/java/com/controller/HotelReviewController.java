package com.controller;

import com.dto.request.SubmitReviewRequest;
import com.dto.response.HotelReviewResponse;
import com.dto.response.MyHotelReviewResponse;
import com.dto.response.ReviewSubmittedResponse;
import com.model.User;
import com.service.ActivityLogService;
import com.service.CurrentUserService;
import com.service.HotelReviewService;
import com.service.ReviewService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Hotel reviews — presentation layer.
 * POST /api/hotel-reviews              — submit {hotelId, rating, comment?}
 * GET  /api/hotel-reviews/hotel/{id}   — all reviews for a hotel
 * GET  /api/hotel-reviews/mine         — the current user's hotel reviews
 */
@RestController
@RequestMapping("/api/hotel-reviews")
@CrossOrigin(origins = "*")
public class HotelReviewController {

    private final HotelReviewService hotelReviewService;
    private final ReviewService      reviewService;
    private final CurrentUserService currentUser;
    private final ActivityLogService logService;

    public HotelReviewController(HotelReviewService hotelReviewService, ReviewService reviewService,
                                 CurrentUserService currentUser, ActivityLogService logService) {
        this.hotelReviewService = hotelReviewService;
        this.reviewService      = reviewService;
        this.currentUser        = currentUser;
        this.logService         = logService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewSubmittedResponse submitReview(@RequestBody SubmitReviewRequest body, HttpServletRequest request) {
        reviewService.ensureReviewsEnabled();   // same FEATURE_REVIEWS switch for both review types
        User user = user();
        ReviewSubmittedResponse result = hotelReviewService.submit(user, body);
        logService.log(user.getUserId(), "HOTEL_REVIEW_SUBMITTED", request);
        return result;
    }

    @GetMapping("/hotel/{hotelId}")
    public List<HotelReviewResponse> getByHotel(@PathVariable Integer hotelId) {
        return hotelReviewService.forHotel(hotelId);
    }

    @GetMapping("/mine")
    public List<MyHotelReviewResponse> getMyReviews() {
        return hotelReviewService.ofUser(user().getUserId());
    }

    private User user() {
        return currentUser.fromContext().orElseThrow(() -> new RuntimeException("User not found"));
    }
}
