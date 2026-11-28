package com.dto.response;

import java.util.List;

/** Response of GET /api/admin/reviews: destination + hotel reviews combined, newest first. */
public record AdminReviewsResponse(List<Row> reviews, int total) {

    /** type = "REVIEW" (destination) or "HOTEL_REVIEW". */
    public record Row(String type, Integer id, Integer userId, String userName, String targetName,
                      Integer rating, String text, String createdAt, boolean flagged) {}
}
