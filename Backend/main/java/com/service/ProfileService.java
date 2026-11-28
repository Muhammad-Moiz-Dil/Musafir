package com.service;

import com.dto.request.ChangePasswordRequest;
import com.dto.request.UpdateProfileRequest;
import com.dto.response.ProfileResponse;
import com.dto.response.UserStatsResponse;
import com.exceptionhandling.ApiException;
import com.exceptionhandling.ValidationException;
import com.model.Trip;
import com.model.User;
import com.model.UserPreferences;
import com.repository.*;
import com.utility.JwtUtil;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The logged-in user's own account: profile, password, avatar, preferences, stats, deletion. */
@Service
public class ProfileService {

    private final UserRepository            userRepo;
    private final UserPreferencesRepository prefRepo;
    private final TripRepository            tripRepo;
    private final TripDestinationRepository tripDestRepo;
    private final FavoriteRepository        favoriteRepo;
    private final BookingRepository         bookingRepo;
    private final PasswordEncoder           passwordEncoder;
    private final JwtUtil                   jwtUtil;
    private final FileStorageService        fileStorage;

    public ProfileService(UserRepository userRepo, UserPreferencesRepository prefRepo, TripRepository tripRepo,
                          TripDestinationRepository tripDestRepo, FavoriteRepository favoriteRepo,
                          BookingRepository bookingRepo, PasswordEncoder passwordEncoder, JwtUtil jwtUtil,
                          FileStorageService fileStorage) {
        this.userRepo        = userRepo;
        this.prefRepo        = prefRepo;
        this.tripRepo        = tripRepo;
        this.tripDestRepo    = tripDestRepo;
        this.favoriteRepo    = favoriteRepo;
        this.bookingRepo     = bookingRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil         = jwtUtil;
        this.fileStorage     = fileStorage;
    }

    /** Full profile of the authenticated user. */
    public User getProfile(String email) {
        return userRepo.findByEmail(email).orElseThrow(() -> new IllegalStateException("User not found."));
    }

    public ProfileResponse toResponse(User u) {
        DateTimeFormatter fmt      = DateTimeFormatter.ofPattern("MMMM yyyy");
        DateTimeFormatter loginFmt = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a");
        return new ProfileResponse(u.getUserId(), u.getEmail(), u.getFullName(), u.getUserType().name(),
                u.getPhoneNumber()    != null ? u.getPhoneNumber()    : "",
                u.getCnic()           != null ? u.getCnic()           : "",
                u.getAddress()        != null ? u.getAddress()        : "",
                u.getProfilePicture() != null ? u.getProfilePicture() : "",
                u.getCreatedAt() != null ? u.getCreatedAt().format(fmt) : "January 2026",
                u.getLastLogin() != null ? u.getLastLogin().format(loginFmt) : "—");
    }

    /** A fresh JWT for the user (needed after an email change, because the token carries the email). */
    public String generateToken(User user) {
        return jwtUtil.generateToken(user.getEmail(), user.getUserType().name());
    }

    /** Update email / name / phone / CNIC / address. Empty values keep the current value. */
    public User updateProfile(String email, UpdateProfileRequest req) {
        User user = getProfile(email);
        Map<String, String> errors = new HashMap<>();

        if (req.email() != null) {
            String newEmail = req.email().trim().toLowerCase();
            if (!newEmail.isEmpty()) {
                if (!newEmail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                    errors.put("email", "Enter a valid email address.");
                } else if (!newEmail.equals(user.getEmail().toLowerCase())) {
                    if (userRepo.existsByEmail(newEmail)) errors.put("email", "This email is already registered to another account.");
                    else user.setEmail(newEmail);
                }
            }
        }

        if (req.fullName() != null) {
            String name = req.fullName().trim();
            if (name.isEmpty())                                errors.put("fullName", "Full name cannot be empty.");
            else if (name.length() < 3 || name.length() > 255) errors.put("fullName", "Name must be between 3 and 255 characters.");
            else if (!name.matches("^[a-zA-Z\\s.\\-']+$"))      errors.put("fullName", "Name can only contain letters, spaces, dots, and hyphens.");
            else user.setFullName(name);
        }

        if (req.phoneNumber() != null) {
            String phone = req.phoneNumber().trim().replaceAll("[\\s\\-]", "");
            if (!phone.isEmpty()) {
                if (!phone.matches("^(03[0-9]{9}|923[0-9]{9})$"))
                    errors.put("phoneNumber", "Phone number must be 11 digits starting with 03 (e.g. 03001234567).");
                else user.setPhoneNumber(phone);
            }
        }

        if (req.cnic() != null) {
            String cnic = req.cnic().trim();
            if (!cnic.isEmpty()) {
                if (!cnic.matches("^\\d{5}-\\d{7}-\\d$")) {
                    errors.put("cnic", "CNIC must be in format XXXXX-XXXXXXX-X.");
                } else if (!cnic.equals(user.getCnic())) {
                    if (userRepo.existsByCnic(cnic)) errors.put("cnic", "This CNIC is already registered to another account.");
                    else user.setCnic(cnic);
                }
            }
        }

        if (req.address() != null) {
            String addr = req.address().trim();
            if (!addr.isEmpty()) user.setAddress(addr);
        }

        if (!errors.isEmpty()) throw validationFailed(errors);
        return userRepo.save(user);
    }

    /** Verifies the current password, then stores the new BCrypt hash. */
    public void changePassword(String email, ChangePasswordRequest req) {
        // Form-level checks (all reported together)
        Map<String, String> formErrors = new HashMap<>();
        if (req.currentPassword() == null || req.currentPassword().isBlank())
            formErrors.put("currentPassword", "Current password is required.");
        if (req.newPassword() == null || req.newPassword().length() < 8)
            formErrors.put("newPassword", "New password must be at least 8 characters.");
        if (req.confirmPassword() == null || !req.confirmPassword().equals(req.newPassword()))
            formErrors.put("confirmPassword", "Passwords do not match.");
        if (!formErrors.isEmpty()) throw validationFailed(formErrors);

        User user = getProfile(email);
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash()))
            throw validationFailed(Map.of("currentPassword", "Current password is incorrect."));
        if (passwordEncoder.matches(req.newPassword(), user.getPasswordHash()))
            throw validationFailed(Map.of("newPassword", "New password must be different from your current password."));

        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepo.save(user);
    }

    /** Stores a new profile picture and returns its URL. */
    public String uploadAvatar(User user, MultipartFile file) {
        String url = fileStorage.storeAvatar(file, user.getUserId(), user.getProfilePicture());
        User fresh = userRepo.findById(user.getUserId()).orElseThrow(() -> new IllegalStateException("User not found."));
        fresh.setProfilePicture(url);
        userRepo.save(fresh);
        return url;
    }

    /** Get or create the user's preferences row. */
    public UserPreferences getPreferences(Integer userId) {
        return prefRepo.findByUserId(userId).orElseGet(() -> {
            UserPreferences p = new UserPreferences();
            p.setUserId(userId);
            return prefRepo.save(p);
        });
    }

    public void savePreferences(Integer userId, String ageGroup, String travelPreferencesJson) {
        UserPreferences pref = getPreferences(userId);
        if (ageGroup != null && !ageGroup.isBlank()) pref.setAgeGroup(ageGroup);
        if (travelPreferencesJson != null) pref.setTravelPreferences(travelPreferencesJson);
        prefRepo.save(pref);
    }

    /** Trips planned, wishlist size, bookings made and distinct destinations of completed trips. */
    public UserStatsResponse stats(Integer userId) {
        List<Trip> trips = tripRepo.findByUserIdOrderByCreatedAtDesc(userId);
        Set<Integer> visited = new HashSet<>();
        trips.stream()
                .filter(t -> t.getStatus() == Trip.TripStatus.COMPLETED)
                .forEach(t -> tripDestRepo.findByTripIdOrderByVisitOrder(t.getTripId())
                        .forEach(td -> visited.add(td.getDestinationId())));
        return new UserStatsResponse(trips.size(), favoriteRepo.findDestinationIdsByUserId(userId).size(),
                bookingRepo.countByUserId(userId), visited.size());
    }

    /** Hard-deletes the account after confirming the password. */
    public void deleteAccount(String email, String password) {
        if (password == null || password.isBlank()) throw validationFailed(Map.of("password", "Password is required."));

        User user = getProfile(email);
        if (!passwordEncoder.matches(password, user.getPasswordHash()))
            throw validationFailed(Map.of("password", "Incorrect password. Please try again."));

        try {
            prefRepo.findByUserId(user.getUserId()).ifPresent(prefRepo::delete);   // preferences first (FK)
            userRepo.delete(user);
        } catch (DataIntegrityViolationException ex) {
            throw ApiException.conflict("Cannot delete account: it has active reservations or data linked to it. Please contact support.");
        }
    }

    private static ValidationException validationFailed(Map<String, String> errors) {
        return new ValidationException(HttpStatus.UNPROCESSABLE_ENTITY, "Validation failed.", errors);
    }
}
