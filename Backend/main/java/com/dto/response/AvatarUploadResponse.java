package com.dto.response;

/** Response of POST /api/users/profile/avatar. */
public record AvatarUploadResponse(String message, String avatarUrl) {}
