package com.dto.request;

/** Body of POST / PUT /api/admin/guidelines. Text values are trimmed by the service. */
public record GuidelineRequest(String destId, String title, String content, String category) {}
