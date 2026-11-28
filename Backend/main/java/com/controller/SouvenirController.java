package com.controller;

import com.dto.response.SouvenirResponse;
import com.service.SouvenirService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Souvenirs — presentation layer.
 * GET /api/souvenirs                  — all active souvenirs
 * GET /api/souvenirs/{destinationId}  — active souvenirs of one destination
 */
@RestController
@RequestMapping("/api/souvenirs")
@CrossOrigin(origins = "*")
public class SouvenirController {

    private final SouvenirService souvenirService;

    public SouvenirController(SouvenirService souvenirService) {
        this.souvenirService = souvenirService;
    }

    @GetMapping
    public List<SouvenirResponse> getAllSouvenirs() {
        return souvenirService.allActive();
    }

    @GetMapping("/{destinationId}")
    public List<SouvenirResponse> getSouvenirsByDestination(@PathVariable Integer destinationId) {
        return souvenirService.activeForDestination(destinationId);
    }
}
