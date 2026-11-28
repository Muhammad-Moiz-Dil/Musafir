package com.controller;

import com.dto.response.DestinationCardResponse;
import com.dto.response.MessageResponse;
import com.model.User;
import com.service.ActivityLogService;
import com.service.CurrentUserService;
import com.service.FavoriteService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Wishlist — presentation layer.
 * GET    /api/favorites        — wishlist destinations
 * GET    /api/favorites/ids    — just the destination ids
 * POST   /api/favorites/{id}   — add
 * DELETE /api/favorites/{id}   — remove
 */
@RestController
@RequestMapping("/api/favorites")
@CrossOrigin(origins = "*")
public class FavoriteController {

    private final FavoriteService    favoriteService;
    private final CurrentUserService currentUser;
    private final ActivityLogService logService;

    public FavoriteController(FavoriteService favoriteService, CurrentUserService currentUser,
                              ActivityLogService logService) {
        this.favoriteService = favoriteService;
        this.currentUser     = currentUser;
        this.logService      = logService;
    }

    @GetMapping
    public List<DestinationCardResponse> getWishlist() {
        return favoriteService.wishlist(user().getUserId());
    }

    @GetMapping("/ids")
    public List<Integer> getIds() {
        return favoriteService.destinationIds(user().getUserId());
    }

    @PostMapping("/{destinationId}")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse add(@PathVariable Integer destinationId, HttpServletRequest request) {
        User user = user();
        favoriteService.add(user.getUserId(), destinationId);
        logService.log(user.getUserId(), "FAVORITE_ADDED", request);
        return MessageResponse.of("Added to wishlist");
    }

    @DeleteMapping("/{destinationId}")
    public MessageResponse remove(@PathVariable Integer destinationId, HttpServletRequest request) {
        User user = user();
        favoriteService.remove(user.getUserId(), destinationId);
        logService.log(user.getUserId(), "FAVORITE_REMOVED", request);
        return MessageResponse.of("Removed from wishlist");
    }

    private User user() {
        return currentUser.fromContext().orElseThrow(() -> new RuntimeException("User not found"));
    }
}
