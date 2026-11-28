package com.service;

import com.model.Destination;
import com.model.Hotel;
import com.model.HotelReview;
import com.model.Review;
import com.repository.DestinationRepository;
import com.repository.HotelRepository;
import com.repository.HotelReviewRepository;
import com.repository.ReviewRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Recalculates the stored average rating of a destination / hotel after a review
 * is added or removed. Previously duplicated in ReviewController, HotelReviewController
 * and AdminController (DRY + Single Responsibility).
 */
@Service
public class RatingService {

    private final ReviewRepository      reviewRepo;
    private final HotelReviewRepository hotelReviewRepo;
    private final DestinationRepository destRepo;
    private final HotelRepository       hotelRepo;

    public RatingService(ReviewRepository reviewRepo, HotelReviewRepository hotelReviewRepo,
                         DestinationRepository destRepo, HotelRepository hotelRepo) {
        this.reviewRepo      = reviewRepo;
        this.hotelReviewRepo = hotelReviewRepo;
        this.destRepo        = destRepo;
        this.hotelRepo       = hotelRepo;
    }

    /** Weighted average: verified reviews count 1.0, general feedback 0.5. */
    public void recalculateDestination(Destination dest) {
        List<Review> allReviews = reviewRepo.findByDestinationId(dest.getDestinationId());
        if (allReviews.isEmpty()) {
            dest.setAverageRating(BigDecimal.ZERO);
            dest.setTotalReviews(0);
            destRepo.save(dest);
            return;
        }
        double weightedSum = 0.0, totalWeight = 0.0;
        for (Review r : allReviews) {
            double w = Boolean.TRUE.equals(r.getVerified()) ? 1.0 : 0.5;
            weightedSum += r.getRating() * w;
            totalWeight += w;
        }
        double avg = totalWeight > 0 ? weightedSum / totalWeight : 0.0;
        dest.setAverageRating(BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP));
        dest.setTotalReviews(allReviews.size());
        destRepo.save(dest);
    }

    /** Plain average of all hotel reviews (null when there are none). */
    public void recalculateHotel(Hotel hotel) {
        List<HotelReview> all = hotelReviewRepo.findByHotelIdOrderByCreatedAtDesc(hotel.getHotelId());
        if (all.isEmpty()) {
            hotel.setAverageRating(null);
            hotel.setTotalReviews(0);
        } else {
            double avg = all.stream().mapToInt(HotelReview::getRating).average().orElse(0);
            hotel.setAverageRating(BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP));
            hotel.setTotalReviews(all.size());
        }
        hotelRepo.save(hotel);
    }
}
