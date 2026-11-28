package com.dto.response;

import java.math.BigDecimal;

/** Souvenir as managed by the admin (includes inactive ones). */
public record AdminSouvenirResponse(
        Integer id, Integer destId, String name, String description, BigDecimal price,
        String imageUrl, String vendorName, boolean isActive
) {}
