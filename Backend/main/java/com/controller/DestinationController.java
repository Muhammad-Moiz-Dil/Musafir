package com.controller;

import com.dto.response.DestinationDetailResponse;
import com.dto.response.DestinationSearchResult;
import com.service.DestinationService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Destinations — presentation layer (search + detail). */
@RestController
@RequestMapping("/api/destinations")
@CrossOrigin(origins = "*")
public class DestinationController {

    private final DestinationService destinationService;

    public DestinationController(DestinationService destinationService) {
        this.destinationService = destinationService;
    }

    /** GET /api/destinations/{id} — active destination detail */
    @GetMapping("/{id}")
    public DestinationDetailResponse getById(@PathVariable Integer id) {
        return destinationService.activeDetail(id);
    }

    /** GET /api/destinations/search?q= — search by name, city, description or landmark */
    @GetMapping("/search")
    public List<DestinationSearchResult> search(@RequestParam(value = "q", defaultValue = "") String q) {
        return destinationService.search(q);
    }
}
