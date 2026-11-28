package com.mapper;

import com.dto.response.*;
import com.model.Hotel;
import com.model.RoomType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** Converts Hotel / RoomType entities into the different response DTOs each screen needs. */
@Component
public class HotelMapper {

    /** Live rating (average + count) computed from the HotelReviews table. */
    public record Rating(BigDecimal average, int total) {}

    public HotelSearchResult toSearchResult(Hotel h, String destinationName) {
        return new HotelSearchResult(h.getHotelId(), h.getHotelName(), h.getStarRating(),
                h.getPricePerNight(), h.getAvailableRooms(), destinationName);
    }

    public HotelSummaryResponse toSummary(Hotel h, String destinationName, Rating r) {
        return new HotelSummaryResponse(h.getHotelId(), h.getHotelName(), h.getDestinationId(), destinationName,
                h.getStarRating(), h.getPricePerNight(), h.getAvailableRooms(), h.getTotalRooms(),
                h.getAmenities(), h.getImageUrl(), h.getDescription(), h.getContactNumber(),
                r.average(), r.total());
    }

    public ManagerHotelResponse toManagerView(Hotel h, String destinationName, Rating r) {
        return new ManagerHotelResponse(h.getHotelId(), h.getHotelName(), h.getDestinationId(), destinationName,
                h.getAddress(), h.getContactNumber(), h.getEmail(), h.getStarRating(),
                h.getPricePerNight(), h.getTotalRooms(), h.getAvailableRooms(),
                h.getAmenities(), h.getImageUrl(), h.getDescription(),
                r.average(), r.total(), h.getIsActive());
    }

    public AdminHotelResponse toAdminView(Hotel h, String destinationName, Rating r, String managerName) {
        return new AdminHotelResponse(h.getHotelId(), h.getHotelName(), h.getDestinationId(), destinationName,
                h.getAddress(), h.getContactNumber(), h.getEmail(), h.getStarRating(),
                h.getPricePerNight(), h.getTotalRooms(), h.getAvailableRooms(),
                h.getAmenities(), h.getImageUrl(), h.getDescription(),
                r.average(), r.total(), h.getIsActive(),
                h.getManagerId(), managerName);
    }

    public HotelDetailResponse toDetail(Hotel h, String destinationName, Rating r, List<RoomType> rooms) {
        List<HotelDetailResponse.RoomSummary> roomTypes = rooms.stream().map(rt -> new HotelDetailResponse.RoomSummary(
                rt.getRoomTypeId(), rt.getTypeName(), rt.getCapacity(), rt.getPricePerNight(),
                rt.getTotalRooms(), rt.getAvailableRooms(), rt.getAmenities(), rt.getDescription(), rt.getImageUrl()
        )).toList();
        return new HotelDetailResponse(h.getHotelId(), h.getHotelName(), h.getDestinationId(), destinationName,
                h.getAddress(), h.getContactNumber(), h.getEmail(), h.getStarRating(),
                h.getPricePerNight(), h.getAvailableRooms(), h.getTotalRooms(),
                h.getAmenities(), h.getImageUrl(), h.getDescription(),
                r.average(), r.total(), roomTypes);
    }

    /** hotelName is null for the public room list and set for hotel-manager endpoints. */
    public RoomTypeResponse toRoomResponse(RoomType rt, String hotelName) {
        return new RoomTypeResponse(rt.getRoomTypeId(), rt.getHotelId(), rt.getTypeName(), rt.getCapacity(),
                rt.getPricePerNight(), rt.getTotalRooms(), rt.getAvailableRooms(),
                rt.getAmenities(), rt.getDescription(), rt.getImageUrl(), rt.getIsActive(), hotelName);
    }
}
