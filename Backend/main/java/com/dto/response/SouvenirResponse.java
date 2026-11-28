package com.dto.response;

import java.math.BigDecimal;

/** A souvenir as shown to tourists (GET /api/souvenirs). */
public record SouvenirResponse(
        Integer id, String name, String description, BigDecimal price, String imageUrl,
        String vendorName, Integer destinationId, String destinationName
) {}
