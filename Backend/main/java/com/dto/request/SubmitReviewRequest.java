package com.dto.request;

/**
 * Body of POST /api/reviews (destination) and POST /api/hotel-reviews (hotel).
 * Ids and rating arrive as text so the service can answer with the original
 * friendly messages ("Invalid rating value", ...) for non-numeric input.
 */
public record SubmitReviewRequest(
        String destinationId,
        String hotelId,
        String rating,
        String reviewText,   // destination review text
        String comment       // hotel review comment
) {}
