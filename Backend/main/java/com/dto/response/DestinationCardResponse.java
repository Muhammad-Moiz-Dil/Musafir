package com.dto.response;

import java.math.BigDecimal;

/** Destination card used by the wishlist (GET /api/favorites). */
public record DestinationCardResponse(Integer id, String name, String city, String description, String imageUrl,
                                      BigDecimal averageRating, Integer totalReviews) {}
