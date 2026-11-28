package com.mapper;

import com.dto.response.*;
import com.model.Destination;
import com.model.Hotel;
import com.model.HotelReview;
import com.model.Review;
import com.model.User;
import org.springframework.stereotype.Component;

/** Converts Review / HotelReview entities into response DTOs. */
@Component
public class ReviewMapper {

    /** Public reviewer name: "Ahmed Tariq Khan" → "Ahmed K.", missing → "Anonymous". */
    public String reviewerName(User u) {
        if (u == null) return "Anonymous";
        String name = u.getFullName();
        if (name == null || name.isBlank()) return "Anonymous";
        String[] parts = name.trim().split("\\s+");
        String display = parts[0];
        if (parts.length > 1) display += " " + parts[parts.length - 1].charAt(0) + ".";
        return display;
    }

    public DestinationReviewResponse toPublic(Review r, User author) {
        return new DestinationReviewResponse(r.getReviewId(), r.getRating(),
                r.getReviewText() != null ? r.getReviewText() : "",
                Boolean.TRUE.equals(r.getVerified()), r.getCreatedAt(), reviewerName(author));
    }

    public MyDestinationReviewResponse toMine(Review r, Destination d) {
        return new MyDestinationReviewResponse(r.getReviewId(), r.getDestinationId(), r.getRating(),
                r.getReviewText() != null ? r.getReviewText() : "", r.getCreatedAt(),
                d != null ? d.getName() : null,
                d != null ? (d.getCity() != null ? d.getCity() : "") : null);
    }

    public HotelReviewResponse toPublic(HotelReview r, User author) {
        return new HotelReviewResponse(r.getHotelReviewId(), r.getRating(),
                r.getComment() != null ? r.getComment() : "",
                r.getBookingId() != null, r.getCreatedAt(), reviewerName(author));
    }

    public MyHotelReviewResponse toMine(HotelReview r, Hotel h) {
        return new MyHotelReviewResponse(r.getHotelReviewId(), r.getHotelId(), r.getRating(),
                r.getComment() != null ? r.getComment() : "", r.getBookingId() != null, r.getCreatedAt(),
                h != null ? h.getHotelName() : null);
    }
}
