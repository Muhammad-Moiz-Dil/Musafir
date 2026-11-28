package com.service;

import com.dto.request.CreateHotelRequest;
import com.dto.request.HotelInfoRequest;
import com.dto.request.UpdateHotelRequest;
import com.dto.response.*;
import com.exceptionhandling.ApiException;
import com.exceptionhandling.ResourceNotFoundException;
import com.exceptionhandling.ValidationException;
import com.mapper.HotelMapper;
import com.model.Hotel;
import com.model.RoomType;
import com.model.User;
import com.repository.DestinationRepository;
import com.repository.HotelRepository;
import com.repository.HotelReviewRepository;
import com.repository.RoomTypeRepository;
import com.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Business rules for hotel listings: search, admin create/update, manager self-service edits.
 * (Moved out of HotelController.)
 */
@Service
public class HotelService {

    private final HotelRepository       hotelRepo;
    private final DestinationRepository destRepo;
    private final RoomTypeRepository    roomTypeRepo;
    private final UserRepository        userRepo;
    private final HotelReviewRepository hotelReviewRepo;
    private final FileStorageService    fileStorage;
    private final HotelMapper           mapper;

    public HotelService(HotelRepository hotelRepo, DestinationRepository destRepo, RoomTypeRepository roomTypeRepo,
                        UserRepository userRepo, HotelReviewRepository hotelReviewRepo,
                        FileStorageService fileStorage, HotelMapper mapper) {
        this.hotelRepo       = hotelRepo;
        this.destRepo        = destRepo;
        this.roomTypeRepo    = roomTypeRepo;
        this.userRepo        = userRepo;
        this.hotelReviewRepo = hotelReviewRepo;
        this.fileStorage     = fileStorage;
        this.mapper          = mapper;
    }

    // ═══ Queries ═══════════════════════════════════════════════════════════

    /** Search active, managed hotels by name and/or destination. */
    public List<HotelSearchResult> search(String q, Integer destinationId) {
        List<Hotel> hotels;
        if (destinationId != null) {
            String trimmed = q.trim();
            hotels = trimmed.length() >= 2
                    ? hotelRepo.findByHotelNameContainingIgnoreCaseAndIsActiveTrueAndDestinationId(trimmed, destinationId)
                    : hotelRepo.findByIsActiveTrueAndDestinationId(destinationId);
        } else {
            if (q.trim().length() < 2) return List.of();   // no destination: require at least 2 chars
            hotels = hotelRepo.findByHotelNameContainingIgnoreCaseAndIsActiveTrue(q.trim());
        }
        return hotels.stream()
                .filter(h -> h.getManagerId() != null)
                .map(h -> mapper.toSearchResult(h, destinationName(h)))
                .toList();
    }

    /** All active hotels that have a manager (tourist listing), best-rated stars first. */
    public List<HotelSummaryResponse> listActive() {
        return hotelRepo.findByIsActiveTrueAndManagerIdIsNotNullOrderByStarRatingDesc().stream()
                .map(h -> mapper.toSummary(h, destinationName(h), liveRating(h.getHotelId())))
                .toList();
    }

    public List<ManagerHotelResponse> hotelsOfManager(Integer managerId) {
        return hotelRepo.findByManagerId(managerId).stream()
                .map(h -> mapper.toManagerView(h, destinationName(h), liveRating(h.getHotelId())))
                .toList();
    }

    /** Every hotel incl. inactive, newest (highest id) first. */
    public List<AdminHotelResponse> listAllForAdmin() {
        List<AdminHotelResponse> result = new ArrayList<>();
        for (Hotel h : hotelRepo.findAll()) {
            String managerName = "Unassigned";
            if (h.getManagerId() != null) {
                managerName = userRepo.findById(h.getManagerId()).map(User::getFullName).orElse("Unknown");
            }
            result.add(mapper.toAdminView(h, destinationName(h), liveRating(h.getHotelId()), managerName));
        }
        result.sort((a, b) -> b.id().compareTo(a.id()));
        return result;
    }

    public List<UserOption> hotelManagers() {
        return userRepo.findByUserType(User.UserType.HotelManager).stream()
                .map(m -> new UserOption(m.getUserId(), m.getFullName(), m.getEmail()))
                .toList();
    }

    /** Active hotel with its active room types (cheapest first). */
    public HotelDetailResponse detail(Integer id) {
        Hotel h = hotelRepo.findByHotelIdAndIsActiveTrue(id).orElseThrow(ResourceNotFoundException::new);
        List<RoomType> rooms = roomTypeRepo.findByHotelIdAndIsActiveTrueOrderByPricePerNightAsc(h.getHotelId());
        return mapper.toDetail(h, destinationName(h), liveRating(h.getHotelId()), rooms);
    }

    // ═══ Admin: create / update ════════════════════════════════════════════

    public void createHotel(CreateHotelRequest req) {
        // Required field validation (same order and messages as before)
        String name = req.hotelName() != null ? req.hotelName().trim() : "";
        if (name.isEmpty()) throw ApiException.badRequest("Hotel name is required");
        if (hotelRepo.existsByHotelNameIgnoreCase(name))
            throw ApiException.badRequest("A hotel with this name already exists");
        if (isBlank(req.destinationId()))  throw ApiException.badRequest("Destination is required");
        if (isBlank(req.managerId()))      throw ApiException.badRequest("Hotel manager is required");
        if (isBlank(req.pricePerNight()))  throw ApiException.badRequest("Price per night is required");
        if (isBlank(req.totalRooms()))     throw ApiException.badRequest("Total rooms is required");
        if (isBlank(req.availableRooms())) throw ApiException.badRequest("Available rooms is required");

        try {
            int destinationId = Integer.parseInt(req.destinationId());
            int managerId     = Integer.parseInt(req.managerId());

            if (!destRepo.existsById(destinationId)) throw ApiException.badRequest("Destination not found");

            User manager = userRepo.findById(managerId).orElse(null);
            if (manager == null || manager.getUserType() != User.UserType.HotelManager)
                throw ApiException.badRequest("Invalid hotel manager selected");

            Hotel hotel = new Hotel();
            hotel.setHotelName(name);
            hotel.setDestinationId(destinationId);
            hotel.setManagerId(managerId);
            hotel.setPricePerNight(new BigDecimal(req.pricePerNight()));
            hotel.setTotalRooms(Integer.parseInt(req.totalRooms()));
            hotel.setAvailableRooms(Integer.parseInt(req.availableRooms()));

            if (!isBlank(req.starRating())) {
                int starRating = Integer.parseInt(req.starRating());
                hotel.setStarRating(starRating > 0 ? starRating : null);
            }
            hotel.setAverageRating(BigDecimal.ZERO);
            hotel.setTotalReviews(0);
            if (req.address() != null) hotel.setAddress(req.address().trim());

            if (isBlank(req.contactNumber())) throw ApiException.badRequest("Contact number is required");
            String contactNumber = req.contactNumber().trim();
            if (hotelRepo.existsByContactNumber(contactNumber))
                throw ApiException.badRequest("A hotel with this phone number already exists");
            hotel.setContactNumber(contactNumber);

            if (req.email() != null)       hotel.setEmail(req.email().trim());
            if (req.description() != null) hotel.setDescription(req.description().trim());
            if (req.amenities() != null)   hotel.setAmenities(req.amenities().trim());

            hotelRepo.save(hotel);
        } catch (ApiException e) {
            throw e;
        } catch (NumberFormatException e) {
            throw ApiException.badRequest("Invalid numeric value provided");
        } catch (DataIntegrityViolationException e) {
            String msg = e.getMostSpecificCause().getMessage();
            if (msg != null && msg.toLowerCase().contains("hotel_name"))
                throw ApiException.badRequest("A hotel with this name already exists");
            throw ApiException.badRequest("Data integrity error: " + e.getMostSpecificCause().getMessage());
        } catch (Exception e) {
            throw ApiException.serverError("Failed to add hotel: " + e.getMessage());
        }
    }

    /** Partial update: only fields present in the request are changed (see UpdateHotelRequest). */
    public void updateHotel(Integer id, UpdateHotelRequest req) {
        Hotel hotel = hotelRepo.findById(id).orElseThrow(() -> ApiException.notFound("Hotel listing not found"));

        if (req.name() != null) {
            String name = required(req.name()).trim();
            if (name.isEmpty()) throw ApiException.badRequest("Hotel name is required");
            if (hotelRepo.existsByHotelNameIgnoreCaseAndHotelIdNot(name, id))
                throw ApiException.badRequest("A hotel with this name already exists");
            hotel.setHotelName(name);
        }
        if (req.pricePerNight() != null) {
            try { hotel.setPricePerNight(new BigDecimal(required(req.pricePerNight()))); }
            catch (NumberFormatException e) { throw ApiException.badRequest("Invalid price"); }
        }
        if (req.totalRooms() != null) {
            try { hotel.setTotalRooms(Integer.parseInt(required(req.totalRooms()))); }
            catch (NumberFormatException e) { throw ApiException.badRequest("Invalid total rooms"); }
        }
        if (req.availableRooms() != null) {
            try { hotel.setAvailableRooms(Integer.parseInt(required(req.availableRooms()))); }
            catch (NumberFormatException e) { throw ApiException.badRequest("Invalid available rooms"); }
        }
        if (req.starRating() != null) {
            try {
                int sr = Integer.parseInt(required(req.starRating()));
                hotel.setStarRating(sr > 0 ? sr : null);
            } catch (NumberFormatException e) { throw ApiException.badRequest("Invalid star rating"); }
        }
        if (req.isActive() != null) {
            hotel.setIsActive(Boolean.parseBoolean(required(req.isActive())));
        }
        if (req.managerId() != null) {
            String mgr = req.managerId().orElse(null);
            if (mgr == null || mgr.isBlank()) {
                hotel.setManagerId(null);   // unassign
            } else {
                try {
                    int managerId = Integer.parseInt(mgr);
                    User manager = userRepo.findById(managerId).orElse(null);
                    if (manager == null || manager.getUserType() != User.UserType.HotelManager)
                        throw ApiException.badRequest("Invalid hotel manager selected");
                    hotel.setManagerId(managerId);
                } catch (NumberFormatException e) {
                    throw ApiException.badRequest("Invalid manager ID");
                }
            }
        }
        if (req.description() != null) {
            hotel.setDescription(req.description().map(String::trim).orElse(null));
        }

        try {
            hotelRepo.save(hotel);
        } catch (DataIntegrityViolationException e) {
            String msg = e.getMostSpecificCause().getMessage();
            if (msg != null && msg.toLowerCase().contains("hotel_name"))
                throw ApiException.badRequest("A hotel with this name already exists");
            if (msg != null && msg.toLowerCase().contains("hotel_phone"))
                throw ApiException.badRequest("A hotel with this phone number already exists");
            throw ApiException.badRequest("Data integrity error: " + e.getMostSpecificCause().getMessage());
        } catch (Exception e) {
            throw ApiException.serverError("Failed to update hotel: " + e.getMessage());
        }
    }

    // ═══ Hotel manager: self-service edits of an owned hotel ══════════════

    /** The hotel, if it exists and is managed by this manager. */
    public Hotel requireOwnedHotel(Integer hotelId, User manager) {
        Hotel hotel = hotelRepo.findById(hotelId).orElseThrow(() -> ApiException.notFound("Hotel not found"));
        if (!manager.getUserId().equals(hotel.getManagerId()))
            throw ApiException.forbidden("You do not manage this hotel");
        return hotel;
    }

    public String uploadImage(Integer hotelId, User manager, MultipartFile file) {
        Hotel hotel = requireOwnedHotel(hotelId, manager);
        String url = fileStorage.storeHotelImage(file, hotelId, hotel.getImageUrl());
        hotel.setImageUrl(url);
        hotelRepo.save(hotel);
        return url;
    }

    public void updateDescription(Integer hotelId, User manager, String description) {
        Hotel hotel = requireOwnedHotel(hotelId, manager);
        String desc = description != null ? description.trim() : "";
        hotel.setDescription(desc.isEmpty() ? null : desc);
        hotelRepo.save(hotel);
    }

    public void updateAmenities(Integer hotelId, User manager, String amenities) {
        Hotel hotel = requireOwnedHotel(hotelId, manager);
        String value = amenities != null ? amenities.trim() : "";
        hotel.setAmenities(value.isEmpty() ? null : value);
        hotelRepo.save(hotel);
    }

    /** Address, contact number (03XX-XXXXXXX, unique), optional email and base rate. */
    public void updateInfo(Integer hotelId, User manager, HotelInfoRequest req) {
        Hotel hotel = requireOwnedHotel(hotelId, manager);
        Map<String, String> errors = new LinkedHashMap<>();

        String address = req.address() != null ? req.address().trim() : "";
        if (address.isEmpty()) errors.put("address", "Address is required");

        String contact = req.contactNumber() != null ? req.contactNumber().trim() : "";
        if (contact.isEmpty()) {
            errors.put("contactNumber", "Contact number is required");
        } else if (!contact.matches("^03\\d{2}-\\d{7}$")) {
            errors.put("contactNumber", "Format must be 03XX-XXXXXXX");
        } else if (hotelRepo.existsByContactNumberAndHotelIdNot(contact, hotelId)) {
            errors.put("contactNumber", "This phone number is already used by another hotel");
        }

        String email = req.email() != null ? req.email().trim() : "";
        if (!email.isEmpty() && !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            errors.put("email", "Enter a valid email address");
        }

        BigDecimal price = null;
        if (isBlank(req.pricePerNight())) {
            errors.put("pricePerNight", "Base rate is required");
        } else {
            try {
                price = new BigDecimal(req.pricePerNight());
                if (price.compareTo(BigDecimal.ONE) < 0) errors.put("pricePerNight", "Base rate must be at least 1");
            } catch (NumberFormatException e) {
                errors.put("pricePerNight", "Enter a valid price");
            }
        }

        if (!errors.isEmpty()) throw new ValidationException(HttpStatus.UNPROCESSABLE_ENTITY, "Validation failed", errors);

        hotel.setAddress(address);
        hotel.setContactNumber(contact);
        hotel.setEmail(email.isEmpty() ? null : email);
        hotel.setPricePerNight(price);
        hotelRepo.save(hotel);
    }

    // ═══ Helpers ═══════════════════════════════════════════════════════════

    private String destinationName(Hotel h) {
        return destRepo.findById(h.getDestinationId()).map(d -> d.getName()).orElse("Unknown");
    }

    /** averageRating and totalReviews calculated live from the HotelReviews table. */
    private HotelMapper.Rating liveRating(Integer hotelId) {
        Double avg   = hotelReviewRepo.avgRatingByHotelId(hotelId);
        long   total = hotelReviewRepo.countByHotelId(hotelId);
        return new HotelMapper.Rating(
                avg != null ? BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP) : null,
                (int) total);
    }

    private static boolean isBlank(String s) { return s == null || s.isBlank(); }

    /** A field that was sent explicitly as JSON null is invalid for this update (was a NullPointerException before). */
    private static String required(Optional<String> field) {
        return field.orElseThrow(() -> ApiException.serverError("An unexpected error occurred. Please try again."));
    }
}
