package com.service;

import com.dto.response.NotificationListResponse;
import com.mapper.NotificationMapper;
import com.model.Notification;
import com.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepo;
    private final NotificationMapper     mapper;

    public NotificationService(NotificationRepository notificationRepo, NotificationMapper mapper) {
        this.notificationRepo = notificationRepo;
        this.mapper           = mapper;
    }

    /** Last 20 notifications for a user (all types, newest first) plus the unread count. */
    public NotificationListResponse latestForUser(Integer userId) {
        List<Notification> latest = notificationRepo.findTop20ByUserIdOrderByCreatedAtDesc(userId);
        return new NotificationListResponse(mapper.toResponses(latest), getUnreadCount(userId));
    }

    /** Total unread count across all notification types. */
    public long getUnreadCount(Integer userId) {
        return notificationRepo.countByUserIdAndIsReadFalse(userId);
    }

    @Transactional
    public void markRead(Integer notificationId, Integer userId) {
        notificationRepo.findById(notificationId).ifPresent(n -> {
            if (n.getUserId().equals(userId)) {
                n.setIsRead(true);
                notificationRepo.save(n);
            }
        });
    }

    @Transactional
    public void markAllRead(Integer userId) {
        notificationRepo.markAllReadForUser(userId);
    }

    @Transactional
    public Notification createNotification(Integer userId, String type, String title,
                                           String message, Integer referenceId, String referenceType) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setReferenceId(referenceId);
        n.setReferenceType(referenceType);
        n.setIsRead(false);
        Notification saved = notificationRepo.save(n);
        return saved;
    }
}
