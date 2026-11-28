package com.service;

import com.dto.request.FlagRequest;
import com.dto.response.AdminReviewsResponse;
import com.dto.response.FlagCreatedResponse;
import com.dto.response.FlagsResponse;
import com.exceptionhandling.ApiException;
import com.model.*;
import com.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Content moderation (UC-21): browse reviews, flag content, resolve / dismiss flags, delete reviews. */
@Service
public class ModerationService {

    private final ReviewRepository         reviewRepo;
    private final HotelReviewRepository    hotelReviewRepo;
    private final FlaggedContentRepository flagRepo;
    private final ActivityLogRepository    logRepo;
    private final UserRepository           userRepo;
    private final DestinationRepository    destRepo;
    private final HotelRepository          hotelRepo;
    private final RatingService            ratingService;

    public ModerationService(ReviewRepository reviewRepo, HotelReviewRepository hotelReviewRepo,
                             FlaggedContentRepository flagRepo, ActivityLogRepository logRepo,
                             UserRepository userRepo, DestinationRepository destRepo, HotelRepository hotelRepo,
                             RatingService ratingService) {
        this.reviewRepo      = reviewRepo;
        this.hotelReviewRepo = hotelReviewRepo;
        this.flagRepo        = flagRepo;
        this.logRepo         = logRepo;
        this.userRepo        = userRepo;
        this.destRepo        = destRepo;
        this.hotelRepo       = hotelRepo;
        this.ratingService   = ratingService;
    }

    /** Destination + hotel reviews combined, newest first, each marked if already flagged. */
    public AdminReviewsResponse allReviews() {
        List<AdminReviewsResponse.Row> rows = new ArrayList<>();
        for (Review r : reviewRepo.findAllByOrderByCreatedAtDesc()) {
            rows.add(new AdminReviewsResponse.Row("REVIEW", r.getReviewId(), r.getUserId(), userName(r.getUserId()),
                    destRepo.findById(r.getDestinationId()).map(Destination::getName).orElse("Unknown Destination"),
                    r.getRating(), r.getReviewText() != null ? r.getReviewText() : "",
                    r.getCreatedAt() != null ? r.getCreatedAt().toString() : null,
                    flagRepo.existsByContentTypeAndContentId("REVIEW", r.getReviewId())));
        }
        for (HotelReview r : hotelReviewRepo.findAllByOrderByCreatedAtDesc()) {
            rows.add(new AdminReviewsResponse.Row("HOTEL_REVIEW", r.getHotelReviewId(), r.getUserId(), userName(r.getUserId()),
                    hotelRepo.findById(r.getHotelId()).map(Hotel::getHotelName).orElse("Unknown Hotel"),
                    r.getRating(), r.getComment() != null ? r.getComment() : "",
                    r.getCreatedAt() != null ? r.getCreatedAt().toString() : null,
                    flagRepo.existsByContentTypeAndContentId("HOTEL_REVIEW", r.getHotelReviewId())));
        }
        rows.sort((a, b) -> {
            if (a.createdAt() == null && b.createdAt() == null) return 0;
            if (a.createdAt() == null) return 1;
            if (b.createdAt() == null) return -1;
            return b.createdAt().compareTo(a.createdAt());
        });
        return new AdminReviewsResponse(rows, rows.size());
    }

    public FlagCreatedResponse flag(String adminEmail, FlagRequest req) {
        String contentType = req.contentType() != null ? req.contentType().trim() : null;
        if (contentType == null || req.contentId() == null)
            throw ApiException.badRequest("contentType and contentId are required");

        Integer contentId;
        try { contentId = Integer.valueOf(req.contentId()); }
        catch (NumberFormatException e) { throw ApiException.badRequest("Invalid contentId"); }

        if (flagRepo.existsByContentTypeAndContentId(contentType, contentId)) throw ApiException.conflict("Already flagged");

        User admin = userRepo.findByEmail(adminEmail).orElseThrow(() -> ApiException.forbidden("Forbidden: Admin only"));

        FlaggedContent flag = new FlaggedContent();
        flag.setContentType(contentType);
        flag.setContentId(contentId);
        flag.setReportedBy(admin.getUserId());
        flag.setReason(req.reason() != null ? req.reason().trim() : null);
        flag.setStatus(FlaggedContent.FlagStatus.Pending);
        flagRepo.save(flag);
        return new FlagCreatedResponse("Flagged successfully", flag.getFlagId());
    }

    public long pendingCount() {
        return flagRepo.countByStatus(FlaggedContent.FlagStatus.Pending);
    }

    /** Pending flags with reporter name and a preview / owner of the flagged content. */
    public FlagsResponse pendingFlags() {
        List<FlagsResponse.Row> rows = new ArrayList<>();
        for (FlaggedContent f : flagRepo.findByStatusOrderByCreatedAtDesc(FlaggedContent.FlagStatus.Pending)) {
            String reportedBy = userRepo.findById(f.getReportedBy()).map(User::getFullName).orElse("Admin");

            String preview = null, targetName = null, userName = null;
            Optional<Integer> userId = null;   // null = content gone (key omitted)
            switch (f.getContentType()) {
                case "REVIEW" -> {
                    Review r = reviewRepo.findById(f.getContentId()).orElse(null);
                    if (r != null) {
                        preview    = r.getReviewText() != null ? r.getReviewText() : "";
                        targetName = destRepo.findById(r.getDestinationId()).map(Destination::getName).orElse("Unknown");
                        userId     = Optional.ofNullable(r.getUserId());
                        userName   = userRepo.findById(r.getUserId()).map(User::getFullName).orElse(null);
                    }
                }
                case "HOTEL_REVIEW" -> {
                    HotelReview r = hotelReviewRepo.findById(f.getContentId()).orElse(null);
                    if (r != null) {
                        preview    = r.getComment() != null ? r.getComment() : "";
                        targetName = hotelRepo.findById(r.getHotelId()).map(Hotel::getHotelName).orElse("Unknown");
                        userId     = Optional.ofNullable(r.getUserId());
                        userName   = userRepo.findById(r.getUserId()).map(User::getFullName).orElse(null);
                    }
                }
                case "LOG" -> {
                    ActivityLog lg = logRepo.findById(f.getContentId()).orElse(null);
                    if (lg != null) {
                        preview    = lg.getAction();
                        targetName = "Activity Log #" + lg.getLogId();
                        userId     = Optional.ofNullable(lg.getUserId());
                        if (lg.getUserId() != null)
                            userName = userRepo.findById(lg.getUserId()).map(User::getFullName).orElse(null);
                    }
                }
                default -> { }
            }

            rows.add(new FlagsResponse.Row(f.getFlagId(), f.getContentType(), f.getContentId(),
                    f.getReason() != null ? f.getReason() : "", f.getStatus().name(),
                    f.getCreatedAt() != null ? f.getCreatedAt().toString() : null,
                    reportedBy,
                    preview    != null ? preview    : "",
                    targetName != null ? targetName : "Unknown",
                    userId,
                    userName   != null ? userName   : "Unknown"));
        }
        return new FlagsResponse(rows, rows.size());
    }

    /** Dismiss = content stays, flag closed as Reviewed. */
    public void dismiss(Integer flagId, String adminEmail) {
        close(flagId, adminEmail, FlaggedContent.FlagStatus.Reviewed);
    }

    /** Resolve = flag closed as Resolved, content preserved. */
    public void resolve(Integer flagId, String adminEmail) {
        close(flagId, adminEmail, FlaggedContent.FlagStatus.Resolved);
    }

    @Transactional
    public void deleteReview(Integer id) {
        Review review = reviewRepo.findById(id).orElseThrow(() -> ApiException.notFound("Review not found"));
        Integer destinationId = review.getDestinationId();
        reviewRepo.deleteById(id);
        destRepo.findById(destinationId).ifPresent(ratingService::recalculateDestination);
        resolvePendingFlags("REVIEW", id);
    }

    @Transactional
    public void deleteHotelReview(Integer id) {
        HotelReview review = hotelReviewRepo.findById(id).orElseThrow(() -> ApiException.notFound("Hotel review not found"));
        Integer hotelId = review.getHotelId();
        hotelReviewRepo.deleteById(id);
        hotelRepo.findById(hotelId).ifPresent(ratingService::recalculateHotel);
        resolvePendingFlags("HOTEL_REVIEW", id);
    }

    private void close(Integer flagId, String adminEmail, FlaggedContent.FlagStatus status) {
        FlaggedContent flag = flagRepo.findById(flagId).orElseThrow(() -> ApiException.notFound("Flag not found"));
        User admin = userRepo.findByEmail(adminEmail).orElse(null);
        flag.setStatus(status);
        if (admin != null) flag.setReviewedBy(admin.getUserId());
        flag.setResolvedAt(LocalDateTime.now());
        flagRepo.save(flag);
    }

    private void resolvePendingFlags(String contentType, Integer contentId) {
        flagRepo.findByContentTypeAndContentId(contentType, contentId).stream()
                .filter(f -> f.getStatus() == FlaggedContent.FlagStatus.Pending)
                .forEach(f -> {
                    f.setStatus(FlaggedContent.FlagStatus.Resolved);
                    f.setResolvedAt(LocalDateTime.now());
                    flagRepo.save(f);
                });
    }

    private String userName(Integer userId) {
        return userRepo.findById(userId).map(User::getFullName).orElse("Unknown");
    }
}
