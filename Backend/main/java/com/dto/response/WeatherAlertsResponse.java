package com.dto.response;

import java.util.List;

/** Response of GET /api/weather/alerts: live weather for wishlist destinations + stored weather alerts. */
public record WeatherAlertsResponse(List<WeatherCardView> liveWeather, List<NotificationResponse> notifications,
                                    long unreadCount) {}
