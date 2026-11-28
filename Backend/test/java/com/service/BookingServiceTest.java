package com.service;

import com.dto.request.CreateBookingRequest;
import com.dto.response.BookingCreatedResponse;
import com.exceptionhandling.ApiException;
import com.mapper.BookingMapper;
import com.mapper.NotificationMapper;
import com.model.Booking;
import com.model.Hotel;
import com.model.Notification;
import com.model.RoomType;
import com.model.User;
import com.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the business layer — no Spring context, no database.
 * Possible because BookingService depends on repository *interfaces* that
 * are injected through its constructor (Dependency Inversion), so they can be mocked.
 */
class BookingServiceTest {

    private BookingRepository      bookingRepo;
    private HotelRepository        hotelRepo;
    private RoomTypeRepository     roomTypeRepo;
    private NotificationRepository notificationRepo;
    private BookingService         service;

    private final User   tourist = User.builder().email("t@gmail.com").fullName("Test Tourist").userType(User.UserType.Tourist).build();
    private final Hotel  hotel   = new Hotel();
    private final RoomType room  = new RoomType();

    @BeforeEach
    void setUp() {
        // Only the data-access interfaces are mocked; the collaborating services are real.
        bookingRepo      = mock(BookingRepository.class);
        hotelRepo        = mock(HotelRepository.class);
        roomTypeRepo     = mock(RoomTypeRepository.class);
        notificationRepo = mock(NotificationRepository.class);
        when(notificationRepo.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        NotificationService notifications = new NotificationService(notificationRepo, new NotificationMapper());
        SettingsService     settings      = new SettingsService(mock(SystemSettingsRepository.class), notificationRepo);

        service = new BookingService(bookingRepo, hotelRepo, mock(UserRepository.class), roomTypeRepo,
                notifications, settings, new BookingMapper());

        tourist.setUserId(7);
        hotel.setHotelId(1);
        hotel.setHotelName("Test Inn");
        hotel.setManagerId(99);
        hotel.setPricePerNight(new BigDecimal("5000"));
        room.setRoomTypeId(3);
        room.setHotelId(1);
        room.setTypeName("Deluxe");
        room.setCapacity(2);
        room.setPricePerNight(new BigDecimal("7000"));
        room.setAvailableRooms(1);
        room.setIsActive(true);

        when(hotelRepo.findByHotelIdAndIsActiveTrue(1)).thenReturn(Optional.of(hotel));
        when(roomTypeRepo.findByIdForUpdate(3)).thenReturn(Optional.of(room));
        when(bookingRepo.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);                  // simulate what JPA does on insert
            if (b.getBookingId() == null)     b.setBookingId(42);
            if (b.getBookingStatus() == null) b.setBookingStatus(Booking.BookingStatus.Pending);
            return b;
        });
    }

    private static String day(int offset) { return LocalDate.now().plusDays(offset).toString(); }

    @Test
    void createBooking_pricesNightsByRoomType_decrementsRoom_andNotifiesManager() {
        BookingCreatedResponse res = service.createBooking(tourist,
                new CreateBookingRequest(1, day(5), day(8), 2, 3));

        assertEquals(42, res.bookingId());
        assertEquals(3, res.nights());
        assertEquals(new BigDecimal("21000"), res.totalCost());          // 3 nights × 7000
        assertEquals(0, room.getAvailableRooms());                       // inventory decremented
        verify(notificationRepo).save(argThat(n ->                       // hotel manager notified
                n.getUserId() == 99 && "BOOKING_REQUEST".equals(n.getType()) && n.getReferenceId() == 42));
    }

    @Test
    void createBooking_rejectsPastCheckIn() {
        ApiException ex = assertThrows(ApiException.class, () ->
                service.createBooking(tourist, new CreateBookingRequest(1, day(-1), day(2), 1, null)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals("Check-in date cannot be in the past", ex.getMessage());
        verifyNoInteractions(bookingRepo);
    }

    @Test
    void createBooking_rejectsTooManyGuestsForRoom() {
        ApiException ex = assertThrows(ApiException.class, () ->
                service.createBooking(tourist, new CreateBookingRequest(1, day(2), day(3), 3, 3)));
        assertEquals("Number of guests exceeds room capacity of 2", ex.getMessage());
    }

    @Test
    void createBooking_unknownHotel_is404() {
        ApiException ex = assertThrows(ApiException.class, () ->
                service.createBooking(tourist, new CreateBookingRequest(555, day(2), day(3), 1, null)));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void cancelBooking_byOwningManager_restoresRoomInventory() {
        Booking booking = new Booking();
        booking.setBookingId(42);
        booking.setHotelId(1);
        booking.setUserId(7);
        booking.setRoomTypeId(3);
        booking.setCheckInDate(LocalDate.now().plusDays(5));
        booking.setBookingStatus(Booking.BookingStatus.Pending);
        room.setAvailableRooms(0);
        when(bookingRepo.findById(42)).thenReturn(Optional.of(booking));
        when(hotelRepo.findById(1)).thenReturn(Optional.of(hotel));
        when(roomTypeRepo.findById(3)).thenReturn(Optional.of(room));

        service.changeStatus(42, Booking.BookingStatus.Cancelled, 99);

        assertEquals(Booking.BookingStatus.Cancelled, booking.getBookingStatus());
        assertEquals(1, room.getAvailableRooms());
    }

    @Test
    void changeStatus_byOtherManager_isForbidden() {
        Booking booking = new Booking();
        booking.setHotelId(1);
        when(bookingRepo.findById(42)).thenReturn(Optional.of(booking));
        when(hotelRepo.findById(1)).thenReturn(Optional.of(hotel));

        ApiException ex = assertThrows(ApiException.class, () ->
                service.changeStatus(42, Booking.BookingStatus.Confirmed, 12345));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }
}
