package com.dto.request;

/** Body of PUT /api/hotels/{id}/info (hotel manager edits contact details and base rate). */
public record HotelInfoRequest(String address, String contactNumber, String email, String pricePerNight) {}
