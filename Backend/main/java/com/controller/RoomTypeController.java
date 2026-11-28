package com.controller;

import com.dto.request.RoomTypeRequest;
import com.dto.response.MessageResponse;
import com.dto.response.RoomTypeResponse;
import com.exceptionhandling.ApiException;
import com.model.User;
import com.service.ActivityLogService;
import com.service.CurrentUserService;
import com.service.RoomTypeService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Presentation layer for room types. Business rules live in RoomTypeService. */
@RestController
@RequestMapping("/api/rooms")
public class RoomTypeController {

    private final RoomTypeService    roomTypeService;
    private final CurrentUserService currentUser;
    private final ActivityLogService logService;

    public RoomTypeController(RoomTypeService roomTypeService, CurrentUserService currentUser,
                              ActivityLogService logService) {
        this.roomTypeService = roomTypeService;
        this.currentUser     = currentUser;
        this.logService      = logService;
    }

    /** GET /api/rooms/hotel/{hotelId} — room types of a hotel */
    @GetMapping("/hotel/{hotelId}")
    public List<RoomTypeResponse> getRoomTypesForHotel(@PathVariable Integer hotelId) {
        return roomTypeService.roomsOfHotel(hotelId);
    }

    /** GET /api/rooms/my — HM: room types across managed hotels */
    @GetMapping("/my")
    public List<RoomTypeResponse> myRoomTypes(Authentication auth) {
        return roomTypeService.roomsOfManager(manager(auth));
    }

    /** POST /api/rooms — HM: add a room type */
    @PostMapping
    public RoomTypeResponse addRoomType(@RequestBody RoomTypeRequest body, Authentication auth, HttpServletRequest request) {
        User manager = manager(auth);
        RoomTypeResponse saved = roomTypeService.addRoomType(manager, body);
        logService.log(manager.getUserId(), "ROOM_ADDED", request);
        return saved;
    }

    /** PUT /api/rooms/{id} — HM: update a room type */
    @PutMapping("/{id}")
    public RoomTypeResponse updateRoomType(@PathVariable Integer id, @RequestBody RoomTypeRequest body,
                                           Authentication auth, HttpServletRequest request) {
        User manager = manager(auth);
        RoomTypeResponse updated = roomTypeService.updateRoomType(manager, id, body);
        logService.log(manager.getUserId(), "ROOM_UPDATED", request);
        return updated;
    }

    /** DELETE /api/rooms/{id} — HM: soft-delete a room type */
    @DeleteMapping("/{id}")
    public MessageResponse deleteRoomType(@PathVariable Integer id, Authentication auth, HttpServletRequest request) {
        User manager = manager(auth);
        roomTypeService.deleteRoomType(manager, id);
        logService.log(manager.getUserId(), "ROOM_REMOVED", request);
        return MessageResponse.of("Room type removed");
    }

    private User manager(Authentication auth) {
        return currentUser.findWithRole(auth, User.UserType.HotelManager)
                .orElseThrow(() -> ApiException.forbidden("Access denied"));
    }
}
