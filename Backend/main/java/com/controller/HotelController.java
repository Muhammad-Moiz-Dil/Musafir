package com.controller;

import com.dto.request.CreateHotelRequest;
import com.dto.request.HotelInfoRequest;
import com.dto.request.HotelTextRequest;
import com.dto.request.UpdateHotelRequest;
import com.dto.response.*;
import com.exceptionhandling.ApiException;
import com.model.User;
import com.service.CurrentUserService;
import com.service.HotelService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Presentation layer for hotel listings. Business rules live in HotelService. */
@RestController
@RequestMapping("/api/hotels")
public class HotelController {

    private final HotelService       hotelService;
    private final CurrentUserService currentUser;

    public HotelController(HotelService hotelService, CurrentUserService currentUser) {
        this.hotelService = hotelService;
        this.currentUser  = currentUser;
    }

    /** GET /api/hotels/search?q=&destinationId= */
    @GetMapping("/search")
    public List<HotelSearchResult> searchHotels(@RequestParam(defaultValue = "") String q,
                                                @RequestParam(required = false) Integer destinationId) {
        return hotelService.search(q, destinationId);
    }

    /** GET /api/hotels/managers — Admin: hotel managers for the dropdown */
    @GetMapping("/managers")
    public List<UserOption> getHotelManagers(Authentication auth) {
        requireRole(auth, User.UserType.Admin);
        return hotelService.hotelManagers();
    }

    /** POST /api/hotels — Admin: create a hotel listing */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse createHotel(@RequestBody CreateHotelRequest body, Authentication auth) {
        requireRole(auth, User.UserType.Admin);
        hotelService.createHotel(body);
        return MessageResponse.of("Hotel added successfully");
    }

    /** GET /api/hotels/my — HotelManager: their assigned hotels */
    @GetMapping("/my")
    public List<ManagerHotelResponse> getMyHotels(Authentication auth) {
        User manager = requireRole(auth, User.UserType.HotelManager);
        return hotelService.hotelsOfManager(manager.getUserId());
    }

    /** GET /api/hotels — active hotels with an assigned manager */
    @GetMapping
    public List<HotelSummaryResponse> getAllHotels() {
        return hotelService.listActive();
    }

    /** GET /api/hotels/admin/all — Admin: all hotels including inactive */
    @GetMapping("/admin/all")
    public List<AdminHotelResponse> getAllHotelsAdmin(Authentication auth) {
        requireRole(auth, User.UserType.Admin);
        return hotelService.listAllForAdmin();
    }

    /** PUT /api/hotels/{id} — Admin: update a hotel listing */
    @PutMapping("/{id}")
    public MessageResponse updateHotel(@PathVariable Integer id, @RequestBody UpdateHotelRequest body, Authentication auth) {
        requireRole(auth, User.UserType.Admin);
        hotelService.updateHotel(id, body);
        return MessageResponse.of("Hotel listing updated successfully");
    }

    /** POST /api/hotels/{id}/image — HotelManager: upload cover photo */
    @PostMapping("/{id}/image")
    public ImageUrlResponse uploadHotelImage(@PathVariable Integer id, @RequestParam("image") MultipartFile file,
                                             Authentication auth) {
        User manager = requireRole(auth, User.UserType.HotelManager);
        String url = hotelService.uploadImage(id, manager, file);
        return new ImageUrlResponse(url, "Hotel image updated");
    }

    /** PUT /api/hotels/{id}/description — HotelManager */
    @PutMapping("/{id}/description")
    public MessageResponse updateHotelDescription(@PathVariable Integer id, @RequestBody HotelTextRequest body,
                                                  Authentication auth) {
        User manager = requireRole(auth, User.UserType.HotelManager);
        hotelService.updateDescription(id, manager, body.description());
        return MessageResponse.of("Description updated successfully");
    }

    /** PUT /api/hotels/{id}/info — HotelManager: address, contact number, price per night */
    @PutMapping("/{id}/info")
    public MessageResponse updateHotelInfo(@PathVariable Integer id, @RequestBody HotelInfoRequest body,
                                           Authentication auth) {
        User manager = requireRole(auth, User.UserType.HotelManager);
        hotelService.updateInfo(id, manager, body);
        return MessageResponse.of("Hotel info updated successfully");
    }

    /** PUT /api/hotels/{id}/amenities — HotelManager */
    @PutMapping("/{id}/amenities")
    public MessageResponse updateHotelAmenities(@PathVariable Integer id, @RequestBody HotelTextRequest body,
                                                Authentication auth) {
        User manager = requireRole(auth, User.UserType.HotelManager);
        hotelService.updateAmenities(id, manager, body.amenities());
        return MessageResponse.of("Amenities updated successfully");
    }

    /** GET /api/hotels/{id} — hotel detail with room types */
    @GetMapping("/{id}")
    public HotelDetailResponse getHotel(@PathVariable Integer id) {
        return hotelService.detail(id);
    }

    private User requireRole(Authentication auth, User.UserType role) {
        if (auth == null) throw ApiException.unauthorized("Unauthorized");
        return currentUser.findWithRole(auth, role).orElseThrow(() -> ApiException.forbidden("Access denied"));
    }
}
