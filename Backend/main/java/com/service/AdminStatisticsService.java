package com.service;

import com.dto.response.StatisticsResponse;
import com.exceptionhandling.ApiException;
import com.model.Booking;
import com.model.Destination;
import com.model.Hotel;
import com.model.User;
import com.repository.BookingRepository;
import com.repository.DestinationRepository;
import com.repository.HotelRepository;
import com.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Platform analytics for the admin dashboard (UC-19). */
@Service
public class AdminStatisticsService {

    private final BookingRepository     bookingRepo;
    private final UserRepository        userRepo;
    private final HotelRepository       hotelRepo;
    private final DestinationRepository destRepo;

    public AdminStatisticsService(BookingRepository bookingRepo, UserRepository userRepo,
                                  HotelRepository hotelRepo, DestinationRepository destRepo) {
        this.bookingRepo = bookingRepo;
        this.userRepo    = userRepo;
        this.hotelRepo   = hotelRepo;
        this.destRepo    = destRepo;
    }

    /**
     * Bookings, revenue and sign-ups between startDate and endDate (YYYY-MM-DD, both optional;
     * default = the last 6 complete months), with a monthly breakdown (max 12 months)
     * and the top 5 destinations by booking count.
     */
    public StatisticsResponse statistics(String startDate, String endDate) {
        LocalDateTime rangeEnd, rangeStart;
        try {
            rangeEnd   = (endDate   != null) ? LocalDate.parse(endDate).atTime(23, 59, 59) : LocalDateTime.now();
            rangeStart = (startDate != null) ? LocalDate.parse(startDate).atStartOfDay()
                                             : rangeEnd.minusMonths(6).toLocalDate().withDayOfMonth(1).atStartOfDay();
        } catch (Exception e) {
            throw ApiException.badRequest("Invalid date format — use YYYY-MM-DD");
        }

        // ── Raw data ─────────────────────────────────────────────
        List<Booking>     bookings = bookingRepo.findByCreatedAtBetween(rangeStart, rangeEnd);
        List<User>        newUsers = userRepo.findByCreatedAtBetween(rangeStart, rangeEnd);
        List<User>        allUsers = userRepo.findAll();
        List<Hotel>       hotels   = hotelRepo.findAll();
        List<Destination> allDests = destRepo.findAll();

        Map<Integer, Integer> hotelToDestId = new HashMap<>();
        for (Hotel h : hotels) hotelToDestId.put(h.getHotelId(), h.getDestinationId());
        Map<Integer, String> destIdToName = new HashMap<>();
        for (Destination d : allDests) destIdToName.put(d.getDestinationId(), d.getName());

        // ── Aggregate bookings ───────────────────────────────────
        BigDecimal totalRevenue = BigDecimal.ZERO;
        Map<Integer, Long> destBookingCount = new LinkedHashMap<>();
        for (Booking b : bookings) {
            totalRevenue = totalRevenue.add(b.getTotalCost() != null ? b.getTotalCost() : BigDecimal.ZERO);
            Integer destId = hotelToDestId.get(b.getHotelId());
            if (destId != null) destBookingCount.merge(destId, 1L, Long::sum);
        }

        // ── Top 5 destinations ───────────────────────────────────
        long maxCount = destBookingCount.values().stream().mapToLong(Long::longValue).max().orElse(1L);
        List<StatisticsResponse.TopDestination> topDests = destBookingCount.entrySet().stream()
                .sorted(Map.Entry.<Integer, Long>comparingByValue().reversed())
                .limit(5)
                .map(e -> new StatisticsResponse.TopDestination(e.getKey(),
                        destIdToName.getOrDefault(e.getKey(), "Unknown"),
                        e.getValue(),
                        (int) Math.round((e.getValue() * 100.0) / maxCount)))
                .toList();

        // ── Monthly breakdown (rangeStart → rangeEnd, capped at 12) ──
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM yyyy");
        List<StatisticsResponse.MonthlyStat> monthly = new ArrayList<>();
        LocalDateTime cursor         = rangeStart.toLocalDate().withDayOfMonth(1).atStartOfDay();
        LocalDateTime lastMonthStart = rangeEnd.toLocalDate().withDayOfMonth(1).atStartOfDay();
        int monthCount = 0;
        while (!cursor.isAfter(lastMonthStart) && monthCount < 12) {
            LocalDateTime mStart = cursor, mEnd = mStart.plusMonths(1).minusSeconds(1);

            long bCount = bookings.stream()
                    .filter(b -> !b.getCreatedAt().isBefore(mStart) && !b.getCreatedAt().isAfter(mEnd)).count();
            BigDecimal mRev = bookings.stream()
                    .filter(b -> !b.getCreatedAt().isBefore(mStart) && !b.getCreatedAt().isAfter(mEnd))
                    .map(b -> b.getTotalCost() != null ? b.getTotalCost() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            long uCount = newUsers.stream()
                    .filter(u -> u.getCreatedAt() != null
                            && !u.getCreatedAt().isBefore(mStart) && !u.getCreatedAt().isAfter(mEnd)).count();

            monthly.add(new StatisticsResponse.MonthlyStat(mStart.format(fmt), bCount, mRev, uCount));
            cursor = cursor.plusMonths(1);
            monthCount++;
        }

        long totalTourists = allUsers.stream().filter(u -> u.getUserType() == User.UserType.Tourist).count();
        long totalHMs      = allUsers.stream().filter(u -> u.getUserType() == User.UserType.HotelManager).count();
        boolean hasData    = !bookings.isEmpty() || !newUsers.isEmpty();

        return new StatisticsResponse(hasData, allUsers.size(), totalTourists, totalHMs, bookings.size(),
                totalRevenue, newUsers.size(), topDests, monthly);
    }
}
