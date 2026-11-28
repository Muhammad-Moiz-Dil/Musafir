package com.service;

import com.dto.request.SubmitReviewRequest;
import com.dto.response.DestinationReviewResponse;
import com.dto.response.MyDestinationReviewResponse;
import com.dto.response.ReviewSubmittedResponse;
import com.exceptionhandling.ApiException;
import com.mapper.ReviewMapper;
import com.model.Destination;
import com.model.Review;
import com.model.Trip;
import com.model.User;
import com.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/**
 * Destination reviews. A review is "verified" when the destination is part of one of
 * the user's COMPLETED trips; verified reviews weigh double in the average rating.
 */
@Service
public class ReviewService {

    private final ReviewRepository          reviewRepo;
    private final TripRepository            tripRepo;
    private final TripDestinationRepository tripDestRepo;
    private final DestinationRepository     destRepo;
    private final UserRepository            userRepo;
    private final SettingsService           settingsService;
    private final RatingService             ratingService;
    private final ReviewMapper              mapper;

    public ReviewService(ReviewRepository reviewRepo, TripRepository tripRepo, TripDestinationRepository tripDestRepo,
                         DestinationRepository destRepo, UserRepository userRepo, SettingsService settingsService,
                         RatingService ratingService, ReviewMapper mapper) {
        this.reviewRepo      = reviewRepo;
        this.tripRepo        = tripRepo;
        this.tripDestRepo    = tripDestRepo;
        this.destRepo        = destRepo;
        this.userRepo        = userRepo;
        this.settingsService = settingsService;
        this.ratingService   = ratingService;
        this.mapper          = mapper;
    }

    public void ensureReviewsEnabled() {
        if (!settingsService.isEnabled("FEATURE_REVIEWS"))
            throw ApiException.unavailable("Review system is currently disabled.");
    }

    @Transactional
    public ReviewSubmittedResponse submit(User user, SubmitReviewRequest req) {
        if (req.destinationId() == null) throw ApiException.badRequest("Destination is required");
        Integer destinationId;
        try { destinationId = Integer.valueOf(req.destinationId()); }
        catch (NumberFormatException e) { throw ApiException.badRequest("Invalid destination"); }

        if (req.rating() == null) throw ApiException.badRequest("Rating is required");
        int rating;
        try { rating = Integer.parseInt(req.rating()); }
        catch (NumberFormatException e) { throw ApiException.badRequest("Invalid rating value"); }
        if (rating < 1 || rating > 5) throw ApiException.badRequest("Rating must be between 1 and 5");

        String reviewText = null;
        if (req.reviewText() != null && !req.reviewText().isBlank()) {
            reviewText = req.reviewText().trim();
            if (reviewText.length() > 1000) throw ApiException.badRequest("Review text must be under 1000 characters");
        }

        Destination dest = destRepo.findById(destinationId).orElse(null);
        if (dest == null || !Boolean.TRUE.equals(dest.getIsActive())) throw ApiException.notFound("Destination not found");

        if (reviewRepo.existsByUserIdAndDestinationId(user.getUserId(), destinationId))
            throw ApiException.conflict("You have already reviewed this destination");

        // Verified: destination must be in a COMPLETED trip of this user
        List<Integer> completedTripIds = tripRepo.findByUserIdOrderByCreatedAtDesc(user.getUserId()).stream()
                .filter(t -> t.getStatus() == Trip.TripStatus.COMPLETED)
                .map(Trip::getTripId)
                .toList();
        boolean isVerified = !completedTripIds.isEmpty() && completedTripIds.stream()
                .anyMatch(tid -> tripDestRepo.existsByTripIdAndDestinationId(tid, destinationId));

        Review review = new Review();
        review.setUserId(user.getUserId());
        review.setDestinationId(destinationId);
        review.setRating(rating);
        review.setReviewText(reviewText);
        review.setVerified(isVerified);
        reviewRepo.save(review);

        ratingService.recalculateDestination(dest);

        String label = isVerified ? "Verified review submitted!" : "General feedback submitted!";
        return new ReviewSubmittedResponse(label, isVerified);
    }

    /** Reviews of an active destination, newest first. */
    public List<DestinationReviewResponse> forDestination(Integer destId) {
        Destination dest = destRepo.findById(destId).orElse(null);
        if (dest == null || !Boolean.TRUE.equals(dest.getIsActive())) throw ApiException.notFound("Destination not found");

        List<Review> reviews = reviewRepo.findByDestinationId(destId);
        reviews.sort(Comparator.comparing(Review::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())));
        return reviews.stream()
                .map(r -> mapper.toPublic(r, userRepo.findById(r.getUserId()).orElse(null)))
                .toList();
    }

    public List<MyDestinationReviewResponse> ofUser(Integer userId) {
        return reviewRepo.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(r -> mapper.toMine(r, destRepo.findById(r.getDestinationId()).orElse(null)))
                .toList();
    }
}
