package com.dto.response;

import java.time.LocalDateTime;

/** A hotel review as shown publicly (reviewer shown as "First L."). */
public record HotelReviewResponse(Integer reviewId, Integer rating, String comment, boolean verified,
                                  LocalDateTime createdAt, String reviewerName) {}
