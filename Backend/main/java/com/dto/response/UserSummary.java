package com.dto.response;

/** The public part of a user returned after login / registration (never the password hash). */
public record UserSummary(Integer id, String email, String fullName, String userType) {}
