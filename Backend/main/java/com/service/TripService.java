package com.service;

import com.dto.request.CreateTripRequest;
import com.dto.response.TripResponse;
import com.exceptionhandling.ApiException;
import com.model.Destination;
import com.model.Review;
import com.model.Trip;
import com.model.TripDestination;
import com.repository.DestinationRepository;
import com.repository.ReviewRepository;
import com.repository.TripDestinationRepository;
import com.repository.TripRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;

/**
 * Trip planning: a trip is a named list of destinations that can be marked COMPLETED
 * (which makes the user's reviews of those destinations "verified"). Completed trips are read-only.
 */
@Service
public class TripService {

    private final TripRepository            tripRepo;
    private final TripDestinationRepository tripDestRepo;
    private final DestinationRepository     destRepo;
    private final ReviewRepository          reviewRepo;

    public TripService(TripRepository tripRepo, TripDestinationRepository tripDestRepo,
                       DestinationRepository destRepo, ReviewRepository reviewRepo) {
        this.tripRepo     = tripRepo;
        this.tripDestRepo = tripDestRepo;
        this.destRepo     = destRepo;
        this.reviewRepo   = reviewRepo;
    }

    /** The user's trips (newest first) with destinations and the user's own review of each. */
    public List<TripResponse> tripsOf(Integer userId) {
        return tripRepo.findByUserIdOrderByCreatedAtDesc(userId).stream().map(trip -> {
            List<TripResponse.Stop> stops = tripDestRepo.findByTripIdOrderByVisitOrder(trip.getTripId()).stream().map(td -> {
                Destination d = destRepo.findById(td.getDestinationId()).orElse(null);
                Optional<Review> review = reviewRepo.findByUserIdAndDestinationId(userId, td.getDestinationId());
                return new TripResponse.Stop(
                        td.getDestinationId(),
                        d != null ? d.getName() : null,
                        d != null ? (d.getCity() != null ? d.getCity() : "") : null,
                        d != null ? (d.getImageUrl() != null ? d.getImageUrl() : "") : null,
                        review.isPresent(),
                        review.map(Review::getRating).orElse(null),
                        review.map(r -> r.getReviewText() != null ? r.getReviewText() : "").orElse(null));
            }).toList();
            return new TripResponse(trip.getTripId(), trip.getTitle(), trip.getStatus().name(),
                    trip.getStartDate(), trip.getEndDate(), trip.getCreatedAt(), stops);
        }).toList();
    }

    public Trip create(Integer userId, CreateTripRequest req) {
        String title = req.title();
        if (title == null || title.trim().isEmpty()) throw ApiException.badRequest("Trip name is required");
        if (title.trim().length() > 255) throw ApiException.badRequest("Trip name must be under 255 characters");

        Trip trip = new Trip();
        trip.setUserId(userId);
        trip.setTitle(title.trim());
        try {
            if (req.startDate() != null && !req.startDate().isBlank()) trip.setStartDate(LocalDate.parse(req.startDate()));
            if (req.endDate()   != null && !req.endDate().isBlank())   trip.setEndDate(LocalDate.parse(req.endDate()));
        } catch (DateTimeParseException e) {
            throw ApiException.badRequest("Invalid date format. Use YYYY-MM-DD");
        }
        if (trip.getStartDate() != null && trip.getEndDate() != null && trip.getEndDate().isBefore(trip.getStartDate()))
            throw ApiException.badRequest("End date cannot be before start date");

        return tripRepo.save(trip);
    }

    public void complete(Integer userId, Integer tripId) {
        Trip trip = ownedTrip(userId, tripId);
        if (trip.getStatus() == Trip.TripStatus.COMPLETED) throw ApiException.conflict("Trip is already completed");
        if (tripDestRepo.findByTripIdOrderByVisitOrder(tripId).isEmpty())
            throw ApiException.badRequest("Add at least one destination before completing the trip");
        trip.setStatus(Trip.TripStatus.COMPLETED);
        tripRepo.save(trip);
    }

    @Transactional
    public void delete(Integer userId, Integer tripId) {
        ownedTrip(userId, tripId);
        tripDestRepo.deleteByTripId(tripId);
        tripRepo.deleteById(tripId);
    }

    public void addDestination(Integer userId, Integer tripId, Integer destId) {
        Trip trip = ownedTrip(userId, tripId);
        if (trip.getStatus() == Trip.TripStatus.COMPLETED) throw ApiException.conflict("Cannot modify a completed trip");

        Destination dest = destRepo.findById(destId).orElse(null);
        if (dest == null || !Boolean.TRUE.equals(dest.getIsActive())) throw ApiException.notFound("Destination not found");
        if (tripDestRepo.existsByTripIdAndDestinationId(tripId, destId))
            throw ApiException.conflict("Destination already in this trip");

        TripDestination td = new TripDestination();
        td.setTripId(tripId);
        td.setDestinationId(destId);
        td.setVisitOrder(tripDestRepo.findByTripIdOrderByVisitOrder(tripId).size() + 1);
        tripDestRepo.save(td);
    }

    @Transactional
    public void removeDestination(Integer userId, Integer tripId, Integer destId) {
        Trip trip = ownedTrip(userId, tripId);
        if (trip.getStatus() == Trip.TripStatus.COMPLETED) throw ApiException.conflict("Cannot modify a completed trip");
        if (!tripDestRepo.existsByTripIdAndDestinationId(tripId, destId))
            throw ApiException.notFound("Destination not in this trip");
        tripDestRepo.deleteByTripIdAndDestinationId(tripId, destId);
    }

    /** Another user's trip is reported as "not found" (doesn't reveal that it exists). */
    private Trip ownedTrip(Integer userId, Integer tripId) {
        Trip trip = tripRepo.findById(tripId).orElse(null);
        if (trip == null || !trip.getUserId().equals(userId)) throw ApiException.notFound("Trip not found");
        return trip;
    }
}
