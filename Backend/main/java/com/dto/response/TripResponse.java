package com.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** A trip with its destinations and whether the user already reviewed each one. */
public record TripResponse(
        Integer tripId, String title, String status, LocalDate startDate, LocalDate endDate,
        LocalDateTime createdAt, List<Stop> destinations
) {
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Stop(
            Integer destinationId, String name, String city, String imageUrl,
            @JsonInclude(JsonInclude.Include.ALWAYS) boolean reviewed,
            Integer userRating, String userReviewText
    ) {}
}
