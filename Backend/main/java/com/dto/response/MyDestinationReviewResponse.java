package com.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

/** One of the current user's destination reviews. */
public record MyDestinationReviewResponse(
        Integer reviewId, Integer destinationId, Integer rating, String reviewText, LocalDateTime createdAt,
        @JsonInclude(JsonInclude.Include.NON_NULL) String destinationName,
        @JsonInclude(JsonInclude.Include.NON_NULL) String destinationCity
) {}
