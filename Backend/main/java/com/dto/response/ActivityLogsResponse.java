package com.dto.response;

import java.util.List;

/** Response of GET /api/admin/logs. */
public record ActivityLogsResponse(List<Row> logs, int total) {

    public record Row(Integer logId, Integer userId, String userName, String action, String ipAddress, String createdAt) {}
}
