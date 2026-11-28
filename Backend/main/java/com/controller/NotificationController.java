package com.controller;

import com.dto.response.CountResponse;
import com.dto.response.MessageResponse;
import com.dto.response.NotificationListResponse;
import com.exceptionhandling.ApiException;
import com.model.User;
import com.service.CurrentUserService;
import com.service.NotificationService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** In-app notifications of the logged-in user — presentation layer. */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final CurrentUserService  currentUser;

    public NotificationController(NotificationService notificationService, CurrentUserService currentUser) {
        this.notificationService = notificationService;
        this.currentUser         = currentUser;
    }

    /** GET /api/notifications — latest 20 + unread count */
    @GetMapping
    public NotificationListResponse getNotifications(Authentication auth) {
        return notificationService.latestForUser(userId(auth));
    }

    /** GET /api/notifications/unread-count — for the bell badge */
    @GetMapping("/unread-count")
    public CountResponse getUnreadCount(Authentication auth) {
        return new CountResponse(notificationService.getUnreadCount(userId(auth)));
    }

    /** PUT /api/notifications/{id}/read — only the owner's notification is changed */
    @PutMapping("/{id}/read")
    public MessageResponse markRead(@PathVariable Integer id, Authentication auth) {
        notificationService.markRead(id, userId(auth));
        return MessageResponse.of("Marked as read");
    }

    /** PUT /api/notifications/read-all */
    @PutMapping("/read-all")
    public MessageResponse markAllRead(Authentication auth) {
        notificationService.markAllRead(userId(auth));
        return MessageResponse.of("All notifications marked as read");
    }

    private Integer userId(Authentication auth) {
        return currentUser.find(auth).map(User::getUserId).orElseThrow(ApiException::unauthorizedNoBody);
    }
}
