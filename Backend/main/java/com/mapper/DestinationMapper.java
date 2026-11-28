package com.mapper;

import com.dto.response.*;
import com.model.Destination;
import com.model.SeasonalData;
import com.model.Souvenir;
import com.model.TravelGuideline;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Converts destination-related entities (destination, guideline, souvenir, seasonal data) into DTOs. */
@Component
public class DestinationMapper {

    private static final String[] MONTH_NAMES = {
            "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    };

    public DestinationDetailResponse toDetail(Destination d) {
        return new DestinationDetailResponse(d.getDestinationId(), d.getName(),
                nz(d.getCity()), nz(d.getDescription()), nz(d.getImageUrl()),
                rating(d), reviews(d), nz(d.getAltitude()), nz(d.getBestTime()), nz(d.getBudgetLevel()));
    }

    public DestinationSearchResult toSearchResult(Destination d) {
        return new DestinationSearchResult(d.getDestinationId(), d.getName(),
                nz(d.getCity()), nz(d.getDescription()), nz(d.getImageUrl()),
                rating(d), reviews(d), d.getLatitude(), d.getLongitude());
    }

    /** Admin view: every editable field plus how many guidelines the destination has. */
    public AdminDestinationResponse toAdminView(Destination d, long guidelineCount) {
        return new AdminDestinationResponse(d.getDestinationId(), d.getName(),
                d.getCountry() != null ? d.getCountry() : "Pakistan",
                nz(d.getCity()), nz(d.getDescription()), nz(d.getImageUrl()),
                d.getLatitude()  != null ? d.getLatitude()  : 0.0,
                d.getLongitude() != null ? d.getLongitude() : 0.0,
                rating(d), reviews(d), nz(d.getSearchKeywords()),
                nz(d.getAltitude()), nz(d.getBestTime()), nz(d.getBudgetLevel()),
                Boolean.TRUE.equals(d.getIsActive()), guidelineCount);
    }

    /** Public guideline (no destination id). */
    public GuidelineResponse toGuideline(TravelGuideline g) {
        return new GuidelineResponse(g.getGuidelineId(), null,
                g.getTitle() != null ? g.getTitle() : "",
                g.getContent() != null ? g.getContent() : "",
                g.getCategory() != null ? g.getCategory() : "General");
    }

    /** Admin guideline list item (includes destId). */
    public GuidelineResponse toAdminGuideline(TravelGuideline g) {
        return new GuidelineResponse(g.getGuidelineId(), g.getDestinationId(),
                g.getTitle() != null ? g.getTitle() : "",
                g.getContent() != null ? g.getContent() : "",
                g.getCategory() != null ? g.getCategory() : "General");
    }

    public SouvenirResponse toSouvenir(Souvenir s) {
        return new SouvenirResponse(s.getSouvenirId(), nz(s.getName()), nz(s.getDescription()),
                s.getPrice() != null ? s.getPrice() : BigDecimal.valueOf(0.0),
                nz(s.getImageUrl()), nz(s.getVendorName()),
                s.getDestination().getDestinationId(),
                s.getDestination().getName() != null ? s.getDestination().getName() : "");
    }

    public AdminSouvenirResponse toAdminSouvenir(Souvenir s, Integer destId) {
        return new AdminSouvenirResponse(s.getSouvenirId(), destId, nz(s.getName()), nz(s.getDescription()),
                s.getPrice() != null ? s.getPrice() : BigDecimal.ZERO,
                nz(s.getImageUrl()), nz(s.getVendorName()), Boolean.TRUE.equals(s.getIsActive()));
    }

    public SeasonalMonthResponse toMonth(SeasonalData s) {
        return new SeasonalMonthResponse(s.getMonth(), MONTH_NAMES[s.getMonth() - 1], s.getTemperature(), s.getRainfall());
    }

    private static String nz(String s)             { return s != null ? s : ""; }
    private static double rating(Destination d)    { return d.getAverageRating() != null ? d.getAverageRating().doubleValue() : 0.0; }
    private static int    reviews(Destination d)   { return d.getTotalReviews()  != null ? d.getTotalReviews() : 0; }
}
