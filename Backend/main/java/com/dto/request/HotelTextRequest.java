package com.dto.request;

/** Body of PUT /api/hotels/{id}/description and /amenities. */
public record HotelTextRequest(String description, String amenities) {}
