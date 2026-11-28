package com.mapper;

import com.dto.response.NotificationResponse;
import com.model.Notification;
import org.springframework.stereotype.Component;

import java.util.List;

/** Notification entity → NotificationResponse DTO (entities are never returned to the client). */
@Component
public class NotificationMapper {

    public NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(n.getNotificationId(), n.getUserId(), n.getType(), n.getTitle(), n.getMessage(),
                n.getReferenceId(), n.getReferenceType(), n.getIsRead(), n.getCreatedAt());
    }

    public List<NotificationResponse> toResponses(List<Notification> list) {
        return list.stream().map(this::toResponse).toList();
    }
}
