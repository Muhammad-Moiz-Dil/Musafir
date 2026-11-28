package com.service;

import com.dto.request.SeasonalMonthRequest;
import com.dto.response.SeasonalDataResponse;
import com.dto.response.SeasonalMonthResponse;
import com.exceptionhandling.ApiException;
import com.mapper.DestinationMapper;
import com.model.Destination;
import com.model.SeasonalData;
import com.repository.SeasonalDataRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/** Monthly climate data (temperature / rainfall) per destination. */
@Service
public class SeasonalInsightsService {

    private final SeasonalDataRepository seasonalDataRepo;
    private final DestinationService     destinationService;
    private final DestinationMapper      mapper;

    public SeasonalInsightsService(SeasonalDataRepository seasonalDataRepo, DestinationService destinationService,
                                   DestinationMapper mapper) {
        this.seasonalDataRepo   = seasonalDataRepo;
        this.destinationService = destinationService;
        this.mapper             = mapper;
    }

    /** Public: months for a destination looked up by its name. */
    public SeasonalDataResponse byDestinationName(String destination) {
        List<SeasonalData> records = (destination == null || destination.isBlank())
                ? List.of()
                : seasonalDataRepo.findByDestination(destination.trim());
        if (records.isEmpty()) throw ApiException.notFound("No seasonal insights available for this location yet.");
        return new SeasonalDataResponse(destination, records.stream().map(mapper::toMonth).toList());
    }

    /** Admin: all stored months of a destination by id. */
    public SeasonalDataResponse forAdmin(Integer destinationId) {
        destinationService.require(destinationId);
        List<SeasonalMonthResponse> months = seasonalDataRepo.findByDestinationDestinationIdOrderByMonthAsc(destinationId)
                .stream().map(mapper::toMonth).toList();
        return new SeasonalDataResponse(null, months);
    }

    /**
     * Admin: upsert monthly rows. Rows with a missing / invalid month are skipped;
     * a non-numeric value stops with 400 (rows before it are already saved, as before).
     */
    public void save(Integer destinationId, List<SeasonalMonthRequest> months) {
        Destination dest = destinationService.require(destinationId);

        for (SeasonalMonthRequest row : months) {
            if (row.month() == null) continue;
            int month;
            try { month = Integer.parseInt(row.month()); } catch (NumberFormatException e) { continue; }
            if (month < 1 || month > 12) continue;

            SeasonalData record = seasonalDataRepo.findByDestinationDestinationIdAndMonth(destinationId, month)
                    .orElseGet(() -> {
                        SeasonalData s = new SeasonalData();
                        s.setDestination(dest);
                        s.setMonth(month);
                        return s;
                    });
            try {
                record.setTemperature(decimal(row.temperature()));
                record.setRainfall(decimal(row.rainfall()));
                record.setAveragePrice(decimal(row.averagePrice()));
            } catch (NumberFormatException e) {
                throw ApiException.badRequest("Invalid numeric value for month " + month);
            }
            seasonalDataRepo.save(record);
        }
    }

    private static BigDecimal decimal(String v) {
        return v != null && !v.isBlank() ? new BigDecimal(v) : null;
    }
}
