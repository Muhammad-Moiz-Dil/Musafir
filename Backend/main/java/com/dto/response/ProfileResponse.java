package com.dto.response;

/** The logged-in user's profile (GET /api/users/profile). Dates are pre-formatted for display. */
public record ProfileResponse(
        Integer id, String email, String fullName, String userType, String phoneNumber, String cnic,
        String address, String profilePicture, String memberSince, String lastLogin
) {}
