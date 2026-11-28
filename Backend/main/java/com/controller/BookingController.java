package com.controller;

import com.dto.request.CreateBookingRequest;
import com.dto.response.BookingCreatedResponse;
import com.dto.response.BookingResponse;
import com.dto.response.ManagerBookingsResponse;
import com.dto.response.MessageResponse;
import com.exceptionhandling.ApiException;
import com.model.Booking;
import com.model.User;
import com.service.ActivityLogService;
import com.service.BookingService;
import com.service.CurrentUserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Presentation layer for bookings: HTTP ⇄ DTO only.
 * All rules (pricing, room locking, ownership, notifications) live in BookingService.
 */
@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService     bookingService;
    private final CurrentUserService currentUser;
    private final ActivityLogService logService;

    public BookingController(BookingService bookingService, CurrentUserService currentUser,
                             ActivityLogService logService) {
        this.bookingService = bookingService;
        this.currentUser    = currentUser;
        this.logService     = logService;
    }

    /** Tourist: create a booking. */
    @PostMapping
    public BookingCreatedResponse createBooking(@RequestBody CreateBookingRequest body,
                                                Authentication auth, HttpServletRequest request) {
        bookingService.ensureBookingEnabled();
        User user = currentUser.find(auth).orElseThrow(() -> ApiException.unauthorized("Unauthorized"));
        BookingCreatedResponse created = bookingService.createBooking(user, body);
        logService.log(user.getUserId(), "BOOKING_CREATED", request);
        return created;
    }

    /** Tourist: own bookings. */
    @GetMapping("/my")
    public List<BookingResponse> myBookings(Authentication auth) {
        User user = currentUser.find(auth).orElseThrow(() -> ApiException.unauthorized("Unauthorized"));
        return bookingService.bookingsOfUser(user.getUserId());
    }

    /** Admin: every booking on the platform. */
    @GetMapping("/admin/all")
    public List<BookingResponse> allBookingsAdmin(Authentication auth) {
        User user = currentUser.find(auth).orElseThrow(() -> ApiException.unauthorized("Unauthorized"));
        if (user.getUserType() != User.UserType.Admin) throw ApiException.forbidden("Access denied");
        return bookingService.allBookings();
    }

    /** Hotel manager: bookings of their assigned hotels. */
    @GetMapping("/all")
    public ManagerBookingsResponse allBookings(Authentication auth) {
        User user = currentUser.find(auth).orElseThrow(() -> ApiException.unauthorized("Unauthorized"));
        if (user.getUserType() != User.UserType.HotelManager) throw ApiException.forbidden("Access denied");
        return bookingService.bookingsForManager(user.getUserId());
    }

    /** Hotel manager: confirm a booking (must own the hotel). */
    @PutMapping("/{id}/confirm")
    public MessageResponse confirmBooking(@PathVariable Integer id, Authentication auth, HttpServletRequest request) {
        return changeStatus(id, Booking.BookingStatus.Confirmed, "BOOKING_CONFIRMED", auth, request);
    }

    /** Hotel manager: cancel a booking (must own the hotel). */
    @PutMapping("/{id}/cancel")
    public MessageResponse cancelBooking(@PathVariable Integer id, Authentication auth, HttpServletRequest request) {
        return changeStatus(id, Booking.BookingStatus.Cancelled, "BOOKING_CANCELLED", auth, request);
    }

    private MessageResponse changeStatus(Integer id, Booking.BookingStatus status, String logAction,
                                         Authentication auth, HttpServletRequest request) {
        User manager = currentUser.findWithRole(auth, User.UserType.HotelManager)
                .orElseThrow(() -> ApiException.forbidden("Access denied"));
        bookingService.changeStatus(id, status, manager.getUserId());
        logService.log(manager.getUserId(), logAction, request);
        return MessageResponse.of("Booking " + status.name().toLowerCase());
    }
}
