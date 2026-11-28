package com.service;

import com.dto.request.AdminDestinationRequest;
import com.dto.response.AdminDestinationResponse;
import com.dto.response.DestinationDetailResponse;
import com.dto.response.DestinationSearchResult;
import com.exceptionhandling.ApiException;
import com.mapper.DestinationMapper;
import com.model.Destination;
import com.repository.DestinationRepository;
import com.repository.TravelGuidelineRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Destinations: public search/detail and admin management. */
@Service
public class DestinationService {

    private final DestinationRepository     destRepo;
    private final TravelGuidelineRepository guidelineRepo;
    private final FileStorageService        fileStorage;
    private final DestinationMapper         mapper;

    public DestinationService(DestinationRepository destRepo, TravelGuidelineRepository guidelineRepo,
                              FileStorageService fileStorage, DestinationMapper mapper) {
        this.destRepo      = destRepo;
        this.guidelineRepo = guidelineRepo;
        this.fileStorage   = fileStorage;
        this.mapper        = mapper;
    }

    // ═══ Public ════════════════════════════════════════════════════════════

    public DestinationDetailResponse activeDetail(Integer id) {
        return mapper.toDetail(requireActive(id));
    }

    /**
     * Search active destinations by name, city, description or landmark keywords.
     * Empty query = all. Only letters, digits, spaces, hyphens and apostrophes are allowed.
     */
    public List<DestinationSearchResult> search(String q) {
        String query = q.trim();
        if (!query.isEmpty() && !query.matches("[a-zA-Z0-9 '\\-]+"))
            throw ApiException.badRequest("Please use letters, numbers, hyphens or apostrophes only");

        List<Destination> results = query.isEmpty()
                ? destRepo.findByIsActiveTrueOrderByNameAsc()
                : destRepo.searchByQuery("%" + query + "%");
        if (results.isEmpty()) throw ApiException.notFound("No destinations found for this search");

        return results.stream().map(mapper::toSearchResult).toList();
    }

    /** Active destination or 404 "Destination not found". */
    public Destination requireActive(Integer id) {
        Destination d = destRepo.findById(id).orElse(null);
        if (d == null || !Boolean.TRUE.equals(d.getIsActive())) throw ApiException.notFound("Destination not found");
        return d;
    }

    /** Any destination (active or not) or 404 "Destination not found". */
    public Destination require(Integer id) {
        return destRepo.findById(id).orElseThrow(() -> ApiException.notFound("Destination not found"));
    }

    // ═══ Admin ═════════════════════════════════════════════════════════════

    public List<AdminDestinationResponse> listAll() {
        return destRepo.findAllByOrderByNameAsc().stream().map(this::toAdminView).toList();
    }

    public AdminDestinationResponse create(AdminDestinationRequest req) {
        String name = req.name();
        if (name == null || name.isEmpty()) throw ApiException.badRequest("Destination name is required");

        Destination d = new Destination();
        d.setName(name);
        d.setCountry(req.country() != null ? req.country() : "Pakistan");
        d.setCity(req.city());
        d.setDescription(req.description());
        d.setImageUrl(req.imageUrl());
        d.setLatitude(req.latitude());
        d.setLongitude(req.longitude());
        d.setSearchKeywords(req.searchKeywords());
        d.setAltitude(req.altitude());
        d.setBestTime(req.bestTime());
        d.setBudgetLevel(req.budgetLevel());
        d.setIsActive(true);
        return toAdminView(destRepo.save(d));
    }

    public AdminDestinationResponse update(Integer id, AdminDestinationRequest req) {
        Destination d = require(id);
        if (req.name()           != null) d.setName(req.name());
        if (req.country()        != null) d.setCountry(req.country());
        if (req.city()           != null) d.setCity(req.city());
        if (req.description()    != null) d.setDescription(req.description());
        if (req.imageUrl()       != null) d.setImageUrl(req.imageUrl());
        if (req.latitude()       != null) d.setLatitude(req.latitude());
        if (req.longitude()      != null) d.setLongitude(req.longitude());
        if (req.searchKeywords() != null) d.setSearchKeywords(req.searchKeywords());
        if (req.altitudeSent())    d.setAltitude(req.altitude());
        if (req.bestTimeSent())    d.setBestTime(req.bestTime());
        if (req.budgetLevelSent()) d.setBudgetLevel(req.budgetLevel());
        return toAdminView(destRepo.save(d));
    }

    /** Flip is_active (hide / show the destination for tourists). */
    public AdminDestinationResponse toggleActive(Integer id) {
        Destination d = require(id);
        d.setIsActive(!Boolean.TRUE.equals(d.getIsActive()));
        return toAdminView(destRepo.save(d));
    }

    public String uploadImage(MultipartFile file) {
        return fileStorage.storeAdminImage(file, "destinations", "dest_");
    }

    private AdminDestinationResponse toAdminView(Destination d) {
        return mapper.toAdminView(d, guidelineRepo.countByDestinationId(d.getDestinationId()));
    }
}
