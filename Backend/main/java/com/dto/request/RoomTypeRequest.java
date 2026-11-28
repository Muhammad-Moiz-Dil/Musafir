package com.dto.request;

import java.util.Optional;

/**
 * Body of POST /api/rooms and PUT /api/rooms/{id} (hotel manager).
 *
 * amenities / description / imageUrl follow patch semantics (see UpdateHotelRequest):
 * absent → null (keep), sent as null → Optional.empty() (clear), value → Optional.of(v).
 */
public class RoomTypeRequest {

    private Integer hotelId;
    private String  typeName;
    private Integer capacity;
    private String  pricePerNight;
    private Integer totalRooms;
    private Integer availableRooms;
    private Optional<String> amenities, description, imageUrl;

    public void setHotelId(Integer v)        { hotelId = v; }
    public void setTypeName(String v)        { typeName = v; }
    public void setCapacity(Integer v)       { capacity = v; }
    public void setPricePerNight(String v)   { pricePerNight = v; }
    public void setTotalRooms(Integer v)     { totalRooms = v; }
    public void setAvailableRooms(Integer v) { availableRooms = v; }
    public void setAmenities(String v)       { amenities   = Optional.ofNullable(v); }
    public void setDescription(String v)     { description = Optional.ofNullable(v); }
    public void setImageUrl(String v)        { imageUrl    = Optional.ofNullable(v); }

    public Integer hotelId()        { return hotelId; }
    public String  typeName()       { return typeName; }
    public Integer capacity()       { return capacity; }
    public String  pricePerNight()  { return pricePerNight; }
    public Integer totalRooms()     { return totalRooms; }
    public Integer availableRooms() { return availableRooms; }
    public Optional<String> amenities()   { return amenities; }
    public Optional<String> description() { return description; }
    public Optional<String> imageUrl()    { return imageUrl; }

    /** Value of an optional text field, or null when absent / sent as null. */
    public static String text(Optional<String> field) {
        return field != null ? field.orElse(null) : null;
    }
}
