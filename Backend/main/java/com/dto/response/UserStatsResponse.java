package com.dto.response;

/** Dashboard counters of the logged-in tourist (GET /api/users/stats). */
public record UserStatsResponse(int tripsPlanned, int wishlistItems, int hotelsBooked, int destinationsVisited) {}
