package com.dto.request;

import java.util.Optional;

/**
 * Body of PUT /api/hotels/{id} (admin, partial update).
 *
 * Patch DTO: Jackson calls a setter only for properties present in the JSON,
 * so each accessor can tell three cases apart:
 *   field absent from JSON   → null              → leave unchanged
 *   field sent as null       → Optional.empty()  → e.g. managerId: null = unassign manager
 *   field sent with a value  → Optional.of(v)    → update
 * (JSON numbers / booleans are accepted and received as text.)
 */
public class UpdateHotelRequest {

    private Optional<String> name, pricePerNight, totalRooms, availableRooms,
                             starRating, isActive, managerId, description;

    public void setName(String v)           { name           = Optional.ofNullable(v); }
    public void setPricePerNight(String v)  { pricePerNight  = Optional.ofNullable(v); }
    public void setTotalRooms(String v)     { totalRooms     = Optional.ofNullable(v); }
    public void setAvailableRooms(String v) { availableRooms = Optional.ofNullable(v); }
    public void setStarRating(String v)     { starRating     = Optional.ofNullable(v); }
    public void setIsActive(String v)       { isActive       = Optional.ofNullable(v); }
    public void setManagerId(String v)      { managerId      = Optional.ofNullable(v); }
    public void setDescription(String v)    { description    = Optional.ofNullable(v); }

    public Optional<String> name()           { return name; }
    public Optional<String> pricePerNight()  { return pricePerNight; }
    public Optional<String> totalRooms()     { return totalRooms; }
    public Optional<String> availableRooms() { return availableRooms; }
    public Optional<String> starRating()     { return starRating; }
    public Optional<String> isActive()       { return isActive; }
    public Optional<String> managerId()      { return managerId; }
    public Optional<String> description()    { return description; }
}
