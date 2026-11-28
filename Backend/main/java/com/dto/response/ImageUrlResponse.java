package com.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Response of image upload endpoints: {"imageUrl": "...", "message"?: "..."}. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ImageUrlResponse(String imageUrl, String message) {
    public static ImageUrlResponse of(String url) { return new ImageUrlResponse(url, null); }
}
