package com.controller;

import com.dto.response.CountResponse;
import com.dto.response.MessageResponse;
import com.dto.response.WeatherAlertsResponse;
import com.dto.response.WeatherCardView;
import com.exceptionhandling.ApiException;
import com.model.User;
import com.service.CurrentUserService;
import com.service.WeatherAlertService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Weather alerts (UC-17) — presentation layer. */
@RestController
@RequestMapping("/api/weather")
public class WeatherAlertController {

    private final WeatherAlertService weatherAlertService;
    private final CurrentUserService  currentUser;

    public WeatherAlertController(WeatherAlertService weatherAlertService, CurrentUserService currentUser) {
        this.weatherAlertService = weatherAlertService;
        this.currentUser         = currentUser;
    }

    /** GET /api/weather/alerts — live weather for wishlist destinations + stored weather alerts */
    @GetMapping("/alerts")
    public WeatherAlertsResponse getAlerts(Authentication auth) {
        return weatherAlertService.getAlertsForUser(userId(auth));
    }

    @GetMapping("/unread-count")
    public CountResponse getUnreadCount(Authentication auth) {
        return new CountResponse(weatherAlertService.getUnreadCount(userId(auth)));
    }

    @PutMapping("/notifications/{id}/read")
    public MessageResponse markRead(@PathVariable Integer id, Authentication auth) {
        weatherAlertService.markRead(id, userId(auth));
        return MessageResponse.of("Marked as read");
    }

    /** GET /api/weather/lookup?name= — current weather for any destination / city name */
    @GetMapping("/lookup")
    public WeatherCardView lookupWeather(@RequestParam String name, Authentication auth) {
        if (auth == null) throw ApiException.unauthorizedNoBody();
        if (name == null || name.isBlank()) throw ApiException.badRequest("Destination name is required");
        return weatherAlertService.lookupWeatherByName(name.trim());
    }

    @PutMapping("/notifications/read-all")
    public MessageResponse markAllRead(Authentication auth) {
        weatherAlertService.markAllRead(userId(auth));
        return MessageResponse.of("All marked as read");
    }

    private Integer userId(Authentication auth) {
        return currentUser.find(auth).map(User::getUserId).orElseThrow(ApiException::unauthorizedNoBody);
    }
}
