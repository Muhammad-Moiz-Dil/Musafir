package com.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

/** One of the current user's hotel reviews. */
public record MyHotelReviewResponse(
        Integer reviewId, Integer hotelId, Integer rating, String comment, boolean verified, LocalDateTime createdAt,
        @JsonInclude(JsonInclude.Include.NON_NULL) String hotelName
) {}
