package com.controller;

import com.dto.response.EmergencyInfoResponse;
import com.dto.response.EmergencySummaryResponse;
import com.service.EmergencyInfoService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Emergency info — presentation layer.
 * GET /api/emergency/{destinationId} — contacts + safety guidelines of a destination
 * GET /api/emergency                 — summary for all active destinations
 */
@RestController
@RequestMapping("/api/emergency")
@CrossOrigin(origins = "*")
public class EmergencyInfoController {

    private final EmergencyInfoService emergencyService;

    public EmergencyInfoController(EmergencyInfoService emergencyService) {
        this.emergencyService = emergencyService;
    }

    @GetMapping("/{destinationId}")
    public EmergencyInfoResponse getByDestination(@PathVariable Integer destinationId) {
        return emergencyService.forDestination(destinationId);
    }

    @GetMapping
    public List<EmergencySummaryResponse> getAllSummary() {
        return emergencyService.summary();
    }
}
