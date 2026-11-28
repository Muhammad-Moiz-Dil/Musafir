package com.controller;

import com.dto.response.DestinationOption;
import com.dto.response.GuidelineResponse;
import com.service.TravelGuidelineService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * UC-07 — Travel Guidelines (presentation layer)
 * GET /api/guidelines/destinations  — active destinations for the dropdown
 * GET /api/guidelines/{destId}      — guidelines of one destination
 *                                     (404 "no_guidelines" → frontend shows "being updated")
 */
@RestController
@RequestMapping("/api/guidelines")
@CrossOrigin(origins = "*")
public class TravelGuidelineController {

    private final TravelGuidelineService guidelineService;

    public TravelGuidelineController(TravelGuidelineService guidelineService) {
        this.guidelineService = guidelineService;
    }

    @GetMapping("/destinations")
    public List<DestinationOption> listDestinations() {
        return guidelineService.destinationOptions();
    }

    @GetMapping("/{destinationId}")
    public List<GuidelineResponse> getByDestination(@PathVariable Integer destinationId) {
        return guidelineService.forDestination(destinationId);
    }
}
