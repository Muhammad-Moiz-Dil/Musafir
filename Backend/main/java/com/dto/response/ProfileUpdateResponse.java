package com.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Response of PUT /api/users/profile. When the email changed, a new JWT is issued
 * (the old token carries the old email) and returned as newToken / newEmail.
 */
public record ProfileUpdateResponse(
        String message,
        ProfileResponse user,
        @JsonInclude(JsonInclude.Include.NON_NULL) String newToken,
        @JsonInclude(JsonInclude.Include.NON_NULL) String newEmail
) {}
