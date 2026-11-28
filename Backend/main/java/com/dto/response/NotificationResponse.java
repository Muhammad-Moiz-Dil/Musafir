package com.dto.response;

import java.time.LocalDateTime;

/** An in-app notification (booking updates, weather alerts, ...). */
public record NotificationResponse(
        Integer notificationId, Integer userId, String type, String title, String message,
        Integer referenceId, String referenceType, Boolean isRead, LocalDateTime createdAt
) {}
