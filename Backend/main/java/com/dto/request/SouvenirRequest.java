package com.dto.request;

/**
 * Body of POST / PUT /api/admin/souvenirs. Text values are trimmed;
 * an unparsable price is ignored; isActive accepts true/false (or "true"/"false").
 */
public record SouvenirRequest(String destId, String name, String description, String vendorName,
                              String imageUrl, String price, String isActive) {}
