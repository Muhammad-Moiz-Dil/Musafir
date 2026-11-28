package com.service;

import com.dto.request.RoomTypeRequest;
import com.dto.response.RoomTypeResponse;
import com.exceptionhandling.ApiException;
import com.exceptionhandling.ResourceNotFoundException;
import com.mapper.HotelMapper;
import com.model.Hotel;
import com.model.RoomType;
import com.model.User;
import com.repository.HotelRepository;
import com.repository.RoomTypeRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Business rules for room types (hotel manager CRUD, public listing). Moved out of RoomTypeController. */
@Service
public class RoomTypeService {

    private final RoomTypeRepository roomTypeRepo;
    private final HotelRepository    hotelRepo;
    private final HotelMapper        mapper;

    public RoomTypeService(RoomTypeRepository roomTypeRepo, HotelRepository hotelRepo, HotelMapper mapper) {
        this.roomTypeRepo = roomTypeRepo;
        this.hotelRepo    = hotelRepo;
        this.mapper       = mapper;
    }

    /** Active room types of a hotel, cheapest first (public). */
    public List<RoomTypeResponse> roomsOfHotel(Integer hotelId) {
        return roomTypeRepo.findByHotelIdAndIsActiveTrueOrderByPricePerNightAsc(hotelId).stream()
                .map(rt -> mapper.toRoomResponse(rt, null))
                .toList();
    }

    /** All active room types across the manager's hotels. */
    public List<RoomTypeResponse> roomsOfManager(User manager) {
        List<Hotel> hotels = hotelRepo.findByManagerId(manager.getUserId());
        if (hotels.isEmpty()) return List.of();

        List<Integer> hotelIds = hotels.stream().map(Hotel::getHotelId).toList();
        Map<Integer, String> hotelNames = new HashMap<>();
        hotels.forEach(h -> hotelNames.put(h.getHotelId(), h.getHotelName()));

        return roomTypeRepo.findByHotelIdInAndIsActiveTrue(hotelIds).stream()
                .map(rt -> mapper.toRoomResponse(rt, hotelNames.getOrDefault(rt.getHotelId(), "Unknown")))
                .toList();
    }

    public RoomTypeResponse addRoomType(User manager, RoomTypeRequest req) {
        Integer hotelId = req.hotelId();
        if (hotelId == null) throw ApiException.badRequest("hotelId is required");

        Hotel hotel = hotelRepo.findById(hotelId).orElse(null);
        if (hotel == null || !manager.getUserId().equals(hotel.getManagerId()))
            throw ApiException.forbidden("You do not manage this hotel");

        if (req.typeName() == null || req.typeName().isBlank())
            throw ApiException.badRequest("typeName is required");
        if (req.pricePerNight() == null)
            throw ApiException.badRequest("pricePerNight is required");

        RoomType rt = new RoomType();
        rt.setHotelId(hotelId);
        rt.setTypeName(req.typeName().trim());
        rt.setCapacity(req.capacity() != null ? req.capacity() : 2);
        rt.setPricePerNight(new BigDecimal(req.pricePerNight()));
        int totalRooms = req.totalRooms() != null ? req.totalRooms() : 1;
        rt.setTotalRooms(totalRooms);
        rt.setAvailableRooms(totalRooms);
        rt.setAmenities(RoomTypeRequest.text(req.amenities()));
        rt.setDescription(RoomTypeRequest.text(req.description()));
        rt.setImageUrl(RoomTypeRequest.text(req.imageUrl()));

        return mapper.toRoomResponse(roomTypeRepo.save(rt), hotel.getHotelName());
    }

    /** Partial update: only fields present in the request change. */
    public RoomTypeResponse updateRoomType(User manager, Integer id, RoomTypeRequest req) {
        RoomType rt = roomTypeRepo.findById(id).orElseThrow(ResourceNotFoundException::new);
        Hotel hotel = requireOwned(rt, manager);

        if (req.typeName() != null)       rt.setTypeName(req.typeName().trim());
        if (req.capacity() != null)       rt.setCapacity(req.capacity());
        if (req.pricePerNight() != null)  rt.setPricePerNight(new BigDecimal(req.pricePerNight()));
        if (req.totalRooms() != null)     rt.setTotalRooms(req.totalRooms());
        if (req.availableRooms() != null) rt.setAvailableRooms(req.availableRooms());
        if (req.amenities() != null)      rt.setAmenities(req.amenities().orElse(null));
        if (req.description() != null)    rt.setDescription(req.description().orElse(null));
        if (req.imageUrl() != null)       rt.setImageUrl(req.imageUrl().orElse(null));

        roomTypeRepo.save(rt);
        return mapper.toRoomResponse(rt, hotel.getHotelName());
    }

    /** Soft delete (isActive = false) so existing bookings keep their room type. */
    public void deleteRoomType(User manager, Integer id) {
        RoomType rt = roomTypeRepo.findById(id).orElseThrow(ResourceNotFoundException::new);
        requireOwned(rt, manager);
        rt.setIsActive(false);
        roomTypeRepo.save(rt);
    }

    private Hotel requireOwned(RoomType rt, User manager) {
        Hotel hotel = hotelRepo.findById(rt.getHotelId()).orElse(null);
        if (hotel == null || !manager.getUserId().equals(hotel.getManagerId()))
            throw ApiException.forbidden("You do not manage this hotel");
        return hotel;
    }
}
