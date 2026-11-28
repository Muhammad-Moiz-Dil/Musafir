package com.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * A travel guideline. destId is only included on the admin endpoints.
 * Also used (without id/destId) inside the emergency info response.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record GuidelineResponse(Integer id, Integer destId, String title, String content, String category) {}
