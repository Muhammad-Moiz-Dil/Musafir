package com.controller;

import com.dto.request.CreateTripRequest;
import com.dto.response.MessageResponse;
import com.dto.response.TripCreatedResponse;
import com.dto.response.TripResponse;
import com.model.Trip;
import com.model.User;
import com.service.ActivityLogService;
import com.service.CurrentUserService;
import com.service.TripService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Trip management — presentation layer.
 * GET    /api/trips                                  — list the user's trips
 * POST   /api/trips                                  — create a trip {title, startDate?, endDate?}
 * PATCH  /api/trips/{tripId}/complete                — mark trip as COMPLETED
 * DELETE /api/trips/{tripId}                         — delete trip + its destinations
 * POST   /api/trips/{tripId}/destinations/{destId}   — add destination to a PLANNED trip
 * DELETE /api/trips/{tripId}/destinations/{destId}   — remove destination from a PLANNED trip
 */
@RestController
@RequestMapping("/api/trips")
@CrossOrigin(origins = "*")
public class TripController {

    private final TripService        tripService;
    private final CurrentUserService currentUser;
    private final ActivityLogService logService;

    public TripController(TripService tripService, CurrentUserService currentUser, ActivityLogService logService) {
        this.tripService = tripService;
        this.currentUser = currentUser;
        this.logService  = logService;
    }

    @GetMapping
    public List<TripResponse> getTrips() {
        return tripService.tripsOf(user().getUserId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TripCreatedResponse createTrip(@RequestBody CreateTripRequest body, HttpServletRequest request) {
        User user = user();
        Trip trip = tripService.create(user.getUserId(), body);
        logService.log(user.getUserId(), "TRIP_CREATED", request);
        return new TripCreatedResponse("Trip created", trip.getTripId());
    }

    @PatchMapping("/{tripId}/complete")
    public MessageResponse markComplete(@PathVariable Integer tripId, HttpServletRequest request) {
        User user = user();
        tripService.complete(user.getUserId(), tripId);
        logService.log(user.getUserId(), "TRIP_COMPLETED", request);
        return MessageResponse.of("Trip marked as completed");
    }

    @DeleteMapping("/{tripId}")
    public MessageResponse deleteTrip(@PathVariable Integer tripId) {
        tripService.delete(user().getUserId(), tripId);
        return MessageResponse.of("Trip deleted");
    }

    @PostMapping("/{tripId}/destinations/{destId}")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse addDestination(@PathVariable Integer tripId, @PathVariable Integer destId) {
        tripService.addDestination(user().getUserId(), tripId, destId);
        return MessageResponse.of("Destination added to trip");
    }

    @DeleteMapping("/{tripId}/destinations/{destId}")
    public MessageResponse removeDestination(@PathVariable Integer tripId, @PathVariable Integer destId) {
        tripService.removeDestination(user().getUserId(), tripId, destId);
        return MessageResponse.of("Destination removed");
    }

    private User user() {
        return currentUser.fromContext().orElseThrow(() -> new RuntimeException("User not found"));
    }
}
