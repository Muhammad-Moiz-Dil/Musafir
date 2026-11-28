package com.dto.request;

/** Body of PUT /api/users/password. */
public record ChangePasswordRequest(String currentPassword, String newPassword, String confirmPassword) {}
