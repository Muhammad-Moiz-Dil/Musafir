package com.controller.admin;

import com.dto.request.AdminDestinationRequest;
import com.dto.request.EmergencyContactsRequest;
import com.dto.request.GuidelineRequest;
import com.dto.response.*;
import com.service.CurrentUserService;
import com.service.DestinationService;
import com.service.EmergencyInfoService;
import com.service.TravelGuidelineService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Admin: destinations and their travel guidelines + emergency contacts. */
@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminDestinationController {

    private final DestinationService     destinationService;
    private final TravelGuidelineService guidelineService;
    private final EmergencyInfoService   emergencyService;
    private final CurrentUserService     currentUser;

    public AdminDestinationController(DestinationService destinationService, TravelGuidelineService guidelineService,
                                      EmergencyInfoService emergencyService, CurrentUserService currentUser) {
        this.destinationService = destinationService;
        this.guidelineService   = guidelineService;
        this.emergencyService   = emergencyService;
        this.currentUser        = currentUser;
    }

    // ── Destinations ─────────────────────────────────────────────

    @GetMapping("/destinations")
    public List<AdminDestinationResponse> getAllDestinations(Authentication auth) {
        currentUser.requireAdmin(auth);
        return destinationService.listAll();
    }

    @PostMapping("/destinations")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminDestinationResponse createDestination(@RequestBody AdminDestinationRequest body, Authentication auth) {
        currentUser.requireAdmin(auth);
        return destinationService.create(body);
    }

    @PutMapping("/destinations/{id}")
    public AdminDestinationResponse updateDestination(@PathVariable Integer id, @RequestBody AdminDestinationRequest body,
                                                      Authentication auth) {
        currentUser.requireAdmin(auth);
        return destinationService.update(id, body);
    }

    @PutMapping("/destinations/{id}/toggle")
    public AdminDestinationResponse toggleDestination(@PathVariable Integer id, Authentication auth) {
        currentUser.requireAdmin(auth);
        return destinationService.toggleActive(id);
    }

    @PostMapping("/destinations/upload-image")
    public ImageUrlResponse uploadDestinationImage(@RequestParam("file") MultipartFile file, Authentication auth) {
        currentUser.requireAdmin(auth);
        return ImageUrlResponse.of(destinationService.uploadImage(file));
    }

    // ── Travel guidelines ────────────────────────────────────────

    @GetMapping("/guidelines")
    public List<GuidelineResponse> getGuidelines(@RequestParam Integer destId, Authentication auth) {
        currentUser.requireAdmin(auth);
        return guidelineService.listForAdmin(destId);
    }

    @PostMapping("/guidelines")
    @ResponseStatus(HttpStatus.CREATED)
    public GuidelineResponse addGuideline(@RequestBody GuidelineRequest body, Authentication auth) {
        currentUser.requireAdmin(auth);
        return guidelineService.add(body);
    }

    @PutMapping("/guidelines/{id}")
    public GuidelineResponse updateGuideline(@PathVariable Integer id, @RequestBody GuidelineRequest body,
                                             Authentication auth) {
        currentUser.requireAdmin(auth);
        return guidelineService.update(id, body);
    }

    @DeleteMapping("/guidelines/{id}")
    public MessageResponse deleteGuideline(@PathVariable Integer id, Authentication auth) {
        currentUser.requireAdmin(auth);
        guidelineService.delete(id);
        return MessageResponse.of("Guideline deleted");
    }

    // ── Emergency contacts ───────────────────────────────────────

    @GetMapping("/emergency/{destId}")
    public AdminEmergencyResponse getEmergency(@PathVariable Integer destId, Authentication auth) {
        currentUser.requireAdmin(auth);
        return emergencyService.getForAdmin(destId);
    }

    @PutMapping("/emergency/{destId}")
    public EmergencySavedResponse upsertEmergency(@PathVariable Integer destId, @RequestBody EmergencyContactsRequest body,
                                                  Authentication auth) {
        currentUser.requireAdmin(auth);
        return emergencyService.upsert(destId, body);
    }
}
