package com.dto.response;

import java.math.BigDecimal;

/** Item of GET /api/hotels/search (trip-cost hotel picker). */
public record HotelSearchResult(Integer id, String name, Integer stars, BigDecimal pricePerNight,
                                Integer availableRooms, String destinationName) {}
