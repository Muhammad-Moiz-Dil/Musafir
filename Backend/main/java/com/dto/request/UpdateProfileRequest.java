package com.dto.request;

/** Body of PUT /api/users/profile. Null or empty fields are left unchanged. */
public record UpdateProfileRequest(String email, String fullName, String phoneNumber, String cnic, String address) {}
