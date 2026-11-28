package com.service;

import com.dto.request.EmergencyContactsRequest;
import com.dto.response.AdminEmergencyResponse;
import com.dto.response.EmergencyInfoResponse;
import com.dto.response.EmergencySavedResponse;
import com.dto.response.EmergencySummaryResponse;
import com.model.Destination;
import com.model.EmergencyInfo;
import com.model.TravelGuideline;
import com.repository.DestinationRepository;
import com.repository.EmergencyInfoRepository;
import com.repository.TravelGuidelineRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Emergency contacts per destination. When a destination has no (or partial) data,
 * Pakistan's national numbers are used as fallbacks (15 police, 1122 ambulance, ...).
 */
@Service
public class EmergencyInfoService {

    private final EmergencyInfoRepository   emergencyRepo;
    private final TravelGuidelineRepository guidelineRepo;
    private final DestinationRepository     destinationRepo;
    private final DestinationService        destinationService;

    public EmergencyInfoService(EmergencyInfoRepository emergencyRepo, TravelGuidelineRepository guidelineRepo,
                                DestinationRepository destinationRepo, DestinationService destinationService) {
        this.emergencyRepo      = emergencyRepo;
        this.guidelineRepo      = guidelineRepo;
        this.destinationRepo    = destinationRepo;
        this.destinationService = destinationService;
    }

    /** Contacts + safety guidelines (falls back to all guidelines when none are tagged "Safety"). */
    public EmergencyInfoResponse forDestination(Integer destinationId) {
        Destination dest = destinationService.requireActive(destinationId);

        Optional<EmergencyInfo> infoOpt = emergencyRepo.findByDestination_DestinationId(destinationId);
        EmergencyInfoResponse.Contacts contacts = infoOpt.map(e -> new EmergencyInfoResponse.Contacts(true,
                nvl(e.getPoliceNumber(),      "15"),
                nvl(e.getAmbulanceNumber(),   "1122"),
                nvl(e.getFireServiceNumber(), "16"),
                nvl(e.getTouristHelpline(),   "1422"),
                nvl(e.getNearestHospital(),   "Contact PTDC"),
                nvl(e.getEmbassyContact(),    "051-111-888-444"),
                e.getCovidRules() != null ? e.getCovidRules() : "")
        ).orElseGet(() -> new EmergencyInfoResponse.Contacts(false,
                "15", "1122", "16", "1422", "Contact local PTDC office", "051-111-888-444", ""));

        List<TravelGuideline> safetyList = guidelineRepo.findByDestinationIdAndCategory(destinationId, "Safety");
        if (safetyList.isEmpty()) safetyList = guidelineRepo.findByDestinationId(destinationId);

        List<EmergencyInfoResponse.Guideline> guidelines = safetyList.stream()
                .map(g -> new EmergencyInfoResponse.Guideline(g.getTitle(), g.getContent(), nvl(g.getCategory(), "General")))
                .toList();

        return new EmergencyInfoResponse(dest.getDestinationId(), dest.getName(), nvl(dest.getCity(), "Pakistan"),
                contacts, guidelines);
    }

    /** All active destinations with their key emergency numbers. */
    public List<EmergencySummaryResponse> summary() {
        return destinationRepo.findByIsActiveTrueOrderByNameAsc().stream().map(dest -> {
            Optional<EmergencyInfo> infoOpt = emergencyRepo.findByDestination_DestinationId(dest.getDestinationId());
            String city = nvl(dest.getCity(), "Pakistan"), img = nvl(dest.getImageUrl(), "");
            return infoOpt.map(e -> new EmergencySummaryResponse(dest.getDestinationId(), dest.getName(), city, img, true,
                    nvl(e.getPoliceNumber(),    "15"),
                    nvl(e.getAmbulanceNumber(), "1122"),
                    nvl(e.getTouristHelpline(), "1422"),
                    nvl(e.getNearestHospital(), "Contact PTDC"))
            ).orElseGet(() -> new EmergencySummaryResponse(dest.getDestinationId(), dest.getName(), city, img, false,
                    "15", "1122", "1422", "Contact local PTDC office"));
        }).toList();
    }

    // ═══ Admin ═════════════════════════════════════════════════════════════

    public AdminEmergencyResponse getForAdmin(Integer destId) {
        Destination dest = destinationService.require(destId);
        EmergencyInfo e = emergencyRepo.findByDestination_DestinationId(destId).orElse(null);
        return new AdminEmergencyResponse(dest.getDestinationId(), dest.getName(),
                e != null ? nz(e.getPoliceNumber())      : "",
                e != null ? nz(e.getAmbulanceNumber())   : "",
                e != null ? nz(e.getFireServiceNumber()) : "",
                e != null ? nz(e.getTouristHelpline())   : "",
                e != null ? nz(e.getNearestHospital())   : "",
                e != null ? nz(e.getEmbassyContact())    : "",
                e != null ? nz(e.getCovidRules())        : "");
    }

    /** Create or update (upsert) the destination's emergency contacts. */
    public EmergencySavedResponse upsert(Integer destId, EmergencyContactsRequest req) {
        Destination dest = destinationService.require(destId);
        EmergencyInfo info = emergencyRepo.findByDestination_DestinationId(destId).orElse(new EmergencyInfo());

        info.setDestination(dest);
        if (req.policeNumber()      != null) info.setPoliceNumber(req.policeNumber().trim());
        if (req.ambulanceNumber()   != null) info.setAmbulanceNumber(req.ambulanceNumber().trim());
        if (req.fireServiceNumber() != null) info.setFireServiceNumber(req.fireServiceNumber().trim());
        if (req.touristHelpline()   != null) info.setTouristHelpline(req.touristHelpline().trim());
        if (req.nearestHospital()   != null) info.setNearestHospital(req.nearestHospital().trim());
        if (req.embassyContact()    != null) info.setEmbassyContact(req.embassyContact().trim());
        if (req.covidRules()        != null) info.setCovidRules(req.covidRules().trim());

        EmergencyInfo saved = emergencyRepo.save(info);
        return new EmergencySavedResponse("Emergency contacts updated", destId, saved.getEmergencyId());
    }

    private static String nvl(String value, String fallback) {
        return (value != null && !value.isBlank()) ? value : fallback;
    }

    private static String nz(String s) { return s != null ? s : ""; }
}
