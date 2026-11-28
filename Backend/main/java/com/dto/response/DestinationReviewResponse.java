package com.dto.response;

import java.time.LocalDateTime;

/** A destination review as shown publicly (reviewer shown as "First L."). */
public record DestinationReviewResponse(Integer reviewId, Integer rating, String reviewText, boolean verified,
                                        LocalDateTime createdAt, String reviewerName) {}
