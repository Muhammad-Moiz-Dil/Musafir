package com.dto.response;

import java.util.List;

/**
 * Response of GET /api/users/recommendations.
 * noMatches = true when nothing matched the user's preferences and the
 * destinations list is the popular (top-rated) fallback instead.
 */
public record RecommendationResponse(boolean noMatches, List<Item> destinations) {

    /** score = preference match points (+ rating tiebreaker); matchReason = matched preferences or "Popular". */
    public record Item(Integer id, String name, String city, String description, String imageUrl,
                       double averageRating, int totalReviews, int score, String matchReason) {}
}
