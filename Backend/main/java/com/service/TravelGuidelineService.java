package com.service;

import com.dto.request.GuidelineRequest;
import com.dto.response.DestinationOption;
import com.dto.response.GuidelineResponse;
import com.exceptionhandling.ApiException;
import com.mapper.DestinationMapper;
import com.model.Destination;
import com.model.TravelGuideline;
import com.repository.DestinationRepository;
import com.repository.TravelGuidelineRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/** Travel guidelines per destination: tourist reading + admin CRUD. */
@Service
public class TravelGuidelineService {

    private final TravelGuidelineRepository guidelineRepo;
    private final DestinationRepository     destRepo;
    private final DestinationService        destinationService;
    private final DestinationMapper         mapper;

    public TravelGuidelineService(TravelGuidelineRepository guidelineRepo, DestinationRepository destRepo,
                                  DestinationService destinationService, DestinationMapper mapper) {
        this.guidelineRepo      = guidelineRepo;
        this.destRepo           = destRepo;
        this.destinationService = destinationService;
        this.mapper             = mapper;
    }

    // ═══ Tourist ═══════════════════════════════════════════════════════════

    /** Active destinations for the dropdown (id + name + city only). */
    public List<DestinationOption> destinationOptions() {
        List<Destination> destinations = destRepo.findByIsActiveTrueOrderByNameAsc();
        if (destinations.isEmpty()) throw ApiException.notFound("No destinations available");
        return destinations.stream()
                .map(d -> new DestinationOption(d.getDestinationId(), d.getName(), d.getCity() != null ? d.getCity() : ""))
                .toList();
    }

    /**
     * Guidelines of an active destination.
     * 404 "no_guidelines" when the destination has none yet — the frontend shows a "being updated" message.
     */
    public List<GuidelineResponse> forDestination(Integer destinationId) {
        destinationService.requireActive(destinationId);
        List<TravelGuideline> guidelines = guidelineRepo.findByDestinationIdOrderByCategoryAscTitleAsc(destinationId);
        if (guidelines.isEmpty()) throw ApiException.notFound("no_guidelines");
        return guidelines.stream().map(mapper::toGuideline).toList();
    }

    // ═══ Admin ═════════════════════════════════════════════════════════════

    public List<GuidelineResponse> listForAdmin(Integer destId) {
        destinationService.require(destId);
        return guidelineRepo.findByDestinationIdOrderByCategoryAscTitleAsc(destId).stream()
                .map(mapper::toAdminGuideline).toList();
    }

    public GuidelineResponse add(GuidelineRequest req) {
        if (req.destId() == null) throw ApiException.badRequest("destId is required");
        Integer destId = Integer.parseInt(req.destId());
        destinationService.require(destId);

        String title = trim(req.title());
        if (title == null || title.isEmpty()) throw ApiException.badRequest("title is required");

        TravelGuideline g = new TravelGuideline();
        g.setDestinationId(destId);
        g.setTitle(title);
        g.setContent(trim(req.content()) != null ? trim(req.content()) : "");
        g.setCategory(trim(req.category()) != null ? trim(req.category()) : "General");
        g.setCreatedAt(LocalDateTime.now());
        g.setUpdatedAt(LocalDateTime.now());
        return toSaved(guidelineRepo.save(g));
    }

    public GuidelineResponse update(Integer id, GuidelineRequest req) {
        TravelGuideline g = guidelineRepo.findById(id).orElseThrow(() -> ApiException.notFound("Guideline not found"));
        if (trim(req.title())    != null) g.setTitle(trim(req.title()));
        if (trim(req.content())  != null) g.setContent(trim(req.content()));
        if (trim(req.category()) != null) g.setCategory(trim(req.category()));
        g.setUpdatedAt(LocalDateTime.now());
        return toSaved(guidelineRepo.save(g));
    }

    public void delete(Integer id) {
        if (guidelineRepo.findById(id).isEmpty()) throw ApiException.notFound("Guideline not found");
        guidelineRepo.deleteById(id);
    }

    /** Freshly saved guideline echoed back exactly as stored. */
    private GuidelineResponse toSaved(TravelGuideline g) {
        return new GuidelineResponse(g.getGuidelineId(), g.getDestinationId(), g.getTitle(), g.getContent(), g.getCategory());
    }

    private static String trim(String v) { return v != null ? v.trim() : null; }
}
