package com.service;

import com.dto.request.CreateBookingRequest;
import com.dto.response.BookingCreatedResponse;
import com.dto.response.BookingResponse;
import com.dto.response.ManagerBookingsResponse;
import com.exceptionhandling.ApiException;
import com.exceptionhandling.ResourceNotFoundException;
import com.mapper.BookingMapper;
import com.model.Booking;
import com.model.Hotel;
import com.model.RoomType;
import com.model.User;
import com.repository.BookingRepository;
import com.repository.HotelRepository;
import com.repository.RoomTypeRepository;
import com.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Business rules for hotel bookings: validation, pricing, room inventory,
 * hotel-manager ownership and notifications.
 * (Moved out of BookingController, which is now a thin HTTP adapter.)
 */
@Service
public class BookingService {

    private final BookingRepository   bookingRepo;
    private final HotelRepository     hotelRepo;
    private final UserRepository      userRepo;
    private final RoomTypeRepository  roomTypeRepo;
    private final NotificationService notificationService;
    private final SettingsService     settingsService;
    private final BookingMapper       bookingMapper;

    public BookingService(BookingRepository bookingRepo, HotelRepository hotelRepo, UserRepository userRepo,
                          RoomTypeRepository roomTypeRepo, NotificationService notificationService,
                          SettingsService settingsService, BookingMapper bookingMapper) {
        this.bookingRepo         = bookingRepo;
        this.hotelRepo           = hotelRepo;
        this.userRepo            = userRepo;
        this.roomTypeRepo        = roomTypeRepo;
        this.notificationService = notificationService;
        this.settingsService     = settingsService;
        this.bookingMapper       = bookingMapper;
    }

    public void ensureBookingEnabled() {
        if (!settingsService.isEnabled("FEATURE_BOOKING"))
            throw ApiException.unavailable("Booking system is currently disabled.");
    }

    /** Tourist creates a booking request (Pending until the hotel manager confirms). */
    @Transactional
    public BookingCreatedResponse createBooking(User user, CreateBookingRequest req) {
        Integer hotelId    = req.hotelId();
        Integer roomTypeId = req.roomTypeId();
        int     guests     = req.guestsOrDefault();

        if (hotelId == null || req.checkInDate() == null || req.checkOutDate() == null)
            throw ApiException.badRequest("hotelId, checkInDate, checkOutDate are required");

        Hotel hotel = hotelRepo.findByHotelIdAndIsActiveTrue(hotelId)
                .orElseThrow(() -> ApiException.notFound("Hotel not found"));

        LocalDate checkIn, checkOut;
        try {
            checkIn  = LocalDate.parse(req.checkInDate());
            checkOut = LocalDate.parse(req.checkOutDate());
        } catch (DateTimeParseException e) {
            throw ApiException.badRequest("Invalid date format. Use YYYY-MM-DD");
        }
        if (checkIn.isBefore(LocalDate.now()))
            throw ApiException.badRequest("Check-in date cannot be in the past");
        if (!checkOut.isAfter(checkIn))
            throw ApiException.badRequest("Check-out date must be after check-in date");

        // ── Room type validation (pessimistic lock prevents double-booking) ────
        RoomType roomType = null;
        if (roomTypeId != null) {
            roomType = roomTypeRepo.findByIdForUpdate(roomTypeId).orElse(null);
            if (roomType == null || !roomType.getIsActive() || !roomType.getHotelId().equals(hotelId))
                throw ApiException.badRequest("Invalid room type for this hotel");
            if (roomType.getAvailableRooms() <= 0)
                throw ApiException.badRequest("No available rooms of this type. Please choose another.");
            if (guests > roomType.getCapacity())
                throw ApiException.badRequest("Number of guests exceeds room capacity of " + roomType.getCapacity());
        }

        // ── Calculate cost ────────────────────────────────────────
        long       nights    = ChronoUnit.DAYS.between(checkIn, checkOut);
        BigDecimal unitPrice = (roomType != null) ? roomType.getPricePerNight() : hotel.getPricePerNight();
        BigDecimal total     = unitPrice.multiply(BigDecimal.valueOf(nights));

        // ── Create booking ────────────────────────────────────────
        Booking booking = new Booking();
        booking.setUserId(user.getUserId());
        booking.setHotelId(hotelId);
        booking.setRoomTypeId(roomTypeId);
        booking.setCheckInDate(checkIn);
        booking.setCheckOutDate(checkOut);
        booking.setNumberOfGuests(guests);
        booking.setTotalCost(total);
        Booking saved = bookingRepo.save(booking);

        // ── Decrement available rooms ─────────────────────────────
        if (roomType != null) {
            roomType.setAvailableRooms(roomType.getAvailableRooms() - 1);
            roomTypeRepo.save(roomType);
        }

        // ── Notify hotel manager ──────────────────────────────────
        if (hotel.getManagerId() != null) {
            String roomLabel = (roomType != null) ? roomType.getTypeName() : "a room";
            notificationService.createNotification(
                    hotel.getManagerId(),
                    "BOOKING_REQUEST",
                    "New Booking Request",
                    user.getFullName() + " has requested " + roomLabel + " at " + hotel.getHotelName()
                            + " (Check-in: " + checkIn + ", Check-out: " + checkOut + "). Booking #" + saved.getBookingId(),
                    saved.getBookingId(),
                    "Booking");
        }

        return new BookingCreatedResponse(
                saved.getBookingId(),
                hotel.getHotelName(),
                roomType != null ? roomType.getTypeName() : null,
                saved.getCheckInDate().toString(),
                saved.getCheckOutDate().toString(),
                nights,
                saved.getTotalCost(),
                saved.getBookingStatus(),
                "Booking request submitted! Hotel will confirm within 24 hours.");
    }

    public List<BookingResponse> bookingsOfUser(Integer userId) {
        return toResponses(bookingRepo.findByUserIdOrderByCreatedAtDesc(userId));
    }

    public List<BookingResponse> allBookings() {
        return toResponses(bookingRepo.findAllByOrderByCreatedAtDesc());
    }

    /** Bookings for the hotels this manager is assigned to. */
    public ManagerBookingsResponse bookingsForManager(Integer managerId) {
        List<Integer> hotelIds = hotelRepo.findByManagerId(managerId).stream().map(Hotel::getHotelId).toList();
        List<Booking> bookings = hotelIds.isEmpty() ? List.of() : bookingRepo.findByHotelIdInOrderByCreatedAtDesc(hotelIds);
        long pending = bookings.stream().filter(b -> b.getBookingStatus() == Booking.BookingStatus.Pending).count();
        return new ManagerBookingsResponse(toResponses(bookings), bookings.size(), pending);
    }

    /**
     * Hotel manager confirms or cancels a booking of a hotel they manage.
     * Cancelling a room-type booking puts the room back into inventory; the tourist is notified.
     */
    public void changeStatus(Integer bookingId, Booking.BookingStatus status, Integer managerId) {
        Booking booking = bookingRepo.findById(bookingId).orElse(null);
        if (booking == null) throw new ResourceNotFoundException();

        Hotel hotel = hotelRepo.findById(booking.getHotelId()).orElse(null);
        if (hotel == null || !managerId.equals(hotel.getManagerId()))
            throw ApiException.forbidden("You do not manage this hotel");

        Booking.BookingStatus oldStatus = booking.getBookingStatus();
        booking.setBookingStatus(status);
        bookingRepo.save(booking);

        // ── If cancelled and had a room type, restore availability ─
        if (status == Booking.BookingStatus.Cancelled
                && booking.getRoomTypeId() != null
                && oldStatus != Booking.BookingStatus.Cancelled) {
            roomTypeRepo.findById(booking.getRoomTypeId()).ifPresent(rt -> {
                rt.setAvailableRooms(rt.getAvailableRooms() + 1);
                roomTypeRepo.save(rt);
            });
        }

        // ── Notify the tourist ────────────────────────────────────
        String hotelName = hotel.getHotelName();
        String roomLabel = "";
        if (booking.getRoomTypeId() != null) {
            roomLabel = roomTypeRepo.findById(booking.getRoomTypeId())
                    .map(rt -> " (" + rt.getTypeName() + ")")
                    .orElse("");
        }

        if (status == Booking.BookingStatus.Confirmed) {
            notificationService.createNotification(
                    booking.getUserId(), "BOOKING_CONFIRMED", "Booking Confirmed!",
                    "Great news! Your booking #" + bookingId + " at " + hotelName + roomLabel
                            + " has been confirmed. Check-in: " + booking.getCheckInDate() + ".",
                    bookingId, "Booking");
        } else if (status == Booking.BookingStatus.Cancelled) {
            notificationService.createNotification(
                    booking.getUserId(), "BOOKING_CANCELLED", "Booking Cancelled",
                    "Your booking #" + bookingId + " at " + hotelName + roomLabel + " has been cancelled by the hotel.",
                    bookingId, "Booking");
        }
    }

    private List<BookingResponse> toResponses(List<Booking> bookings) {
        return bookings.stream().map(b -> bookingMapper.toResponse(
                b,
                hotelRepo.findById(b.getHotelId()).orElse(null),
                userRepo.findById(b.getUserId()).orElse(null),
                b.getRoomTypeId() != null ? roomTypeRepo.findById(b.getRoomTypeId()).orElse(null) : null
        )).toList();
    }

}
