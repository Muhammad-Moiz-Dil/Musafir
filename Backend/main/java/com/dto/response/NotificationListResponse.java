package com.dto.response;

import java.util.List;

/** Response of GET /api/notifications: the latest 20 notifications and the unread count. */
public record NotificationListResponse(List<NotificationResponse> notifications, long unreadCount) {}
