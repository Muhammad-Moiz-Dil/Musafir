package com.service;

import com.dto.request.SouvenirRequest;
import com.dto.response.AdminSouvenirResponse;
import com.dto.response.SouvenirResponse;
import com.exceptionhandling.ApiException;
import com.mapper.DestinationMapper;
import com.model.Destination;
import com.model.Souvenir;
import com.repository.DestinationRepository;
import com.repository.SouvenirRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

/** Local souvenirs per destination: tourist browsing + admin CRUD. */
@Service
public class SouvenirService {

    private final SouvenirRepository    souvenirRepo;
    private final DestinationRepository destinationRepo;
    private final DestinationService    destinationService;
    private final FileStorageService    fileStorage;
    private final DestinationMapper     mapper;

    public SouvenirService(SouvenirRepository souvenirRepo, DestinationRepository destinationRepo,
                           DestinationService destinationService, FileStorageService fileStorage,
                           DestinationMapper mapper) {
        this.souvenirRepo       = souvenirRepo;
        this.destinationRepo    = destinationRepo;
        this.destinationService = destinationService;
        this.fileStorage        = fileStorage;
        this.mapper             = mapper;
    }

    // ═══ Tourist ═══════════════════════════════════════════════════════════

    public List<SouvenirResponse> allActive() {
        List<Souvenir> souvenirs = souvenirRepo.findByIsActiveTrue();
        if (souvenirs.isEmpty()) throw ApiException.notFound("No souvenirs available at the moment.");
        return souvenirs.stream().map(mapper::toSouvenir).toList();
    }

    public List<SouvenirResponse> activeForDestination(Integer destinationId) {
        List<Souvenir> souvenirs = (destinationId != null && destinationRepo.existsById(destinationId))
                ? souvenirRepo.findByDestination_DestinationIdAndIsActiveTrue(destinationId)
                : List.of();
        if (souvenirs.isEmpty()) throw ApiException.notFound("No local souvenirs listed for this area yet.");
        return souvenirs.stream().map(mapper::toSouvenir).toList();
    }

    // ═══ Admin ═════════════════════════════════════════════════════════════

    /** All souvenirs (incl. inactive) of a destination, by name. */
    public List<AdminSouvenirResponse> listForAdmin(Integer destId) {
        destinationService.require(destId);
        return souvenirRepo.findByDestination_DestinationIdOrderByNameAsc(destId).stream()
                .map(s -> mapper.toAdminSouvenir(s, s.getDestination().getDestinationId()))
                .toList();
    }

    public AdminSouvenirResponse add(SouvenirRequest req) {
        if (req.destId() == null) throw ApiException.badRequest("destId is required");
        Integer destId = Integer.parseInt(req.destId());
        Destination dest = destinationService.require(destId);

        String name = trim(req.name());
        if (name == null || name.isEmpty()) throw ApiException.badRequest("name is required");

        Souvenir s = new Souvenir();
        s.setDestination(dest);
        s.setName(name);
        s.setDescription(trim(req.description()));
        s.setVendorName(trim(req.vendorName()));
        s.setImageUrl(trim(req.imageUrl()));
        s.setIsActive(true);
        applyPrice(s, req.price());

        Souvenir saved = souvenirRepo.save(s);
        return mapper.toAdminSouvenir(saved, destId);
    }

    public AdminSouvenirResponse update(Integer id, SouvenirRequest req) {
        Souvenir s = souvenirRepo.findById(id).orElseThrow(() -> ApiException.notFound("Souvenir not found"));
        if (trim(req.name())        != null) s.setName(trim(req.name()));
        if (trim(req.description()) != null) s.setDescription(trim(req.description()));
        if (trim(req.vendorName())  != null) s.setVendorName(trim(req.vendorName()));
        if (trim(req.imageUrl())    != null) s.setImageUrl(trim(req.imageUrl()));
        applyPrice(s, req.price());
        if (req.isActive() != null) s.setIsActive(Boolean.parseBoolean(req.isActive()));

        Souvenir saved = souvenirRepo.save(s);
        return mapper.toAdminSouvenir(saved, saved.getDestination().getDestinationId());
    }

    public void delete(Integer id) {
        if (souvenirRepo.findById(id).isEmpty()) throw ApiException.notFound("Souvenir not found");
        souvenirRepo.deleteById(id);
    }

    public String uploadImage(MultipartFile file) {
        return fileStorage.storeAdminImage(file, "souvenirs", "souv_");
    }

    /** Sets the price when it is a valid number; invalid input is ignored (original behaviour). */
    private static void applyPrice(Souvenir s, String price) {
        if (price != null && !price.isBlank()) {
            try { s.setPrice(new BigDecimal(price)); } catch (Exception ignored) {}
        }
    }

    private static String trim(String v) { return v != null ? v.trim() : null; }
}
