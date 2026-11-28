package com.service;

import com.dto.response.DestinationCardResponse;
import com.exceptionhandling.ApiException;
import com.model.Destination;
import com.model.Favorite;
import com.repository.DestinationRepository;
import com.repository.FavoriteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** The tourist's wishlist of destinations (only active destinations are shown). */
@Service
public class FavoriteService {

    private final FavoriteRepository    favoriteRepo;
    private final DestinationRepository destinationRepo;

    public FavoriteService(FavoriteRepository favoriteRepo, DestinationRepository destinationRepo) {
        this.favoriteRepo    = favoriteRepo;
        this.destinationRepo = destinationRepo;
    }

    public List<DestinationCardResponse> wishlist(Integer userId) {
        return favoriteRepo.findByUserIdOrderByAddedAtDesc(userId).stream()
                .map(f -> destinationRepo.findById(f.getDestinationId()).orElse(null))
                .filter(Objects::nonNull)
                .filter(d -> Boolean.TRUE.equals(d.getIsActive()))
                .map(d -> new DestinationCardResponse(
                        d.getDestinationId(), d.getName(),
                        d.getCity() != null ? d.getCity() : "",
                        d.getDescription() != null ? d.getDescription() : "",
                        d.getImageUrl() != null ? d.getImageUrl() : "",
                        d.getAverageRating() != null ? d.getAverageRating() : BigDecimal.ZERO,
                        d.getTotalReviews() != null ? d.getTotalReviews() : 0))
                .toList();
    }

    public List<Integer> destinationIds(Integer userId) {
        return favoriteRepo.findDestinationIdsByUserId(userId);
    }

    public void add(Integer userId, Integer destinationId) {
        Destination dest = destinationRepo.findById(destinationId).orElse(null);
        if (dest == null || !Boolean.TRUE.equals(dest.getIsActive())) throw ApiException.notFound("Destination not found");
        if (favoriteRepo.existsByUserIdAndDestinationId(userId, destinationId)) throw ApiException.conflict("Already in wishlist");

        Favorite fav = new Favorite();
        fav.setUserId(userId);
        fav.setDestinationId(destinationId);
        favoriteRepo.save(fav);
    }

    @Transactional
    public void remove(Integer userId, Integer destinationId) {
        if (!favoriteRepo.existsByUserIdAndDestinationId(userId, destinationId)) throw ApiException.notFound("Not in wishlist");
        favoriteRepo.deleteByUserIdAndDestinationId(userId, destinationId);
    }
}
