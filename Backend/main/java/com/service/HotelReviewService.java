package com.service;

import com.dto.request.SubmitReviewRequest;
import com.dto.response.HotelReviewResponse;
import com.dto.response.MyHotelReviewResponse;
import com.dto.response.ReviewSubmittedResponse;
import com.exceptionhandling.ApiException;
import com.mapper.ReviewMapper;
import com.model.Booking;
import com.model.Hotel;
import com.model.HotelReview;
import com.model.User;
import com.repository.BookingRepository;
import com.repository.HotelRepository;
import com.repository.HotelReviewRepository;
import com.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Hotel reviews. A review is "verified" when the user has a Confirmed/Completed booking at that hotel. */
@Service
public class HotelReviewService {

    private final HotelReviewRepository hotelReviewRepo;
    private final HotelRepository       hotelRepo;
    private final BookingRepository     bookingRepo;
    private final UserRepository        userRepo;
    private final RatingService         ratingService;
    private final ReviewMapper          mapper;

    public HotelReviewService(HotelReviewRepository hotelReviewRepo, HotelRepository hotelRepo,
                              BookingRepository bookingRepo, UserRepository userRepo,
                              RatingService ratingService, ReviewMapper mapper) {
        this.hotelReviewRepo = hotelReviewRepo;
        this.hotelRepo       = hotelRepo;
        this.bookingRepo     = bookingRepo;
        this.userRepo        = userRepo;
        this.ratingService   = ratingService;
        this.mapper          = mapper;
    }

    @Transactional
    public ReviewSubmittedResponse submit(User user, SubmitReviewRequest req) {
        if (req.hotelId() == null) throw ApiException.badRequest("Hotel is required");
        Integer hotelId;
        try { hotelId = Integer.valueOf(req.hotelId()); }
        catch (NumberFormatException e) { throw ApiException.badRequest("Invalid hotel"); }

        if (req.rating() == null) throw ApiException.badRequest("Rating is required");
        int rating;
        try { rating = Integer.parseInt(req.rating()); }
        catch (NumberFormatException e) { throw ApiException.badRequest("Invalid rating"); }
        if (rating < 1 || rating > 5) throw ApiException.badRequest("Rating must be between 1 and 5");

        String comment = null;
        if (req.comment() != null && !req.comment().isBlank()) {
            comment = req.comment().trim();
            if (comment.length() > 1000) throw ApiException.badRequest("Comment must be under 1000 characters");
        }

        Hotel hotel = hotelRepo.findById(hotelId).orElse(null);
        if (hotel == null || !Boolean.TRUE.equals(hotel.getIsActive())) throw ApiException.notFound("Hotel not found");

        if (hotelReviewRepo.existsByUserIdAndHotelId(user.getUserId(), hotelId))
            throw ApiException.conflict("You have already reviewed this hotel");

        // Verified = has a Confirmed or Completed booking → store booking_id
        List<Booking> verifiedBookings = bookingRepo.findByUserIdAndHotelIdAndBookingStatusIn(
                user.getUserId(), hotelId, List.of(Booking.BookingStatus.Confirmed, Booking.BookingStatus.Completed));

        HotelReview review = new HotelReview();
        review.setUserId(user.getUserId());
        review.setHotelId(hotelId);
        review.setRating(rating);
        review.setComment(comment);
        if (!verifiedBookings.isEmpty()) review.setBookingId(verifiedBookings.get(0).getBookingId());
        hotelReviewRepo.save(review);

        ratingService.recalculateHotel(hotel);

        boolean verified = !verifiedBookings.isEmpty();
        return new ReviewSubmittedResponse(verified ? "Verified review submitted!" : "Review submitted!", verified);
    }

    public List<HotelReviewResponse> forHotel(Integer hotelId) {
        Hotel hotel = hotelRepo.findById(hotelId).orElse(null);
        if (hotel == null || !Boolean.TRUE.equals(hotel.getIsActive())) throw ApiException.notFound("Hotel not found");
        return hotelReviewRepo.findByHotelIdOrderByCreatedAtDesc(hotelId).stream()
                .map(r -> mapper.toPublic(r, userRepo.findById(r.getUserId()).orElse(null)))
                .toList();
    }

    public List<MyHotelReviewResponse> ofUser(Integer userId) {
        return hotelReviewRepo.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(r -> mapper.toMine(r, hotelRepo.findById(r.getHotelId()).orElse(null)))
                .toList();
    }
}
