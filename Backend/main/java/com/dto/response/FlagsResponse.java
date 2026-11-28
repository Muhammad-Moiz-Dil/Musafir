package com.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.Optional;

/** Response of GET /api/admin/flags: pending flagged content with a preview of the content. */
public record FlagsResponse(List<Row> flags, int total) {

    /**
     * userId is an Optional because it has three states:
     *   omitted          – the flagged content no longer exists
     *   null             – an activity log entry without a user
     *   the author's id  – otherwise
     */
    public record Row(Integer flagId, String contentType, Integer contentId, String reason, String status,
                      String createdAt, String reportedByName, String preview, String targetName,
                      @JsonInclude(JsonInclude.Include.NON_NULL) Optional<Integer> userId,
                      String userName) {}
}
