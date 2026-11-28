package com.service;

import com.dto.request.RegisterRequest;
import com.dto.response.LoginResponse;
import com.dto.response.UserSummary;
import com.exceptionhandling.ApiException;
import com.exceptionhandling.ValidationException;
import com.model.User;
import com.repository.UserRepository;
import com.utility.JwtUtil;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/** Account registration and authentication (issues JWTs). */
@Service
public class UserService {

    private final UserRepository  userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil         jwtUtil;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository  = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil         = jwtUtil;
    }

    /**
     * Registers a new Tourist or HotelManager account (Admins cannot self-register).
     * Duplicate email → 409, other rule violations → 422, both with field errors.
     */
    public User register(RegisterRequest request) {
        Map<String, String> errors = new HashMap<>();

        if (userRepository.existsByEmail(request.email().toLowerCase())) {
            errors.put("email", "An account with this email already exists.");
        }
        if (request.cnic() != null && !request.cnic().isBlank() && userRepository.existsByCnic(request.cnic())) {
            errors.put("cnic", "This CNIC is already registered.");
        }
        if (User.UserType.Admin.name().equalsIgnoreCase(request.userType())) {
            errors.put("userType", "Admin accounts cannot be self-registered.");
        }
        if (!errors.isEmpty()) {
            HttpStatus status = errors.containsKey("email") ? HttpStatus.CONFLICT : HttpStatus.UNPROCESSABLE_ENTITY;
            throw new ValidationException(status, "Validation failed.", errors);
        }

        User user = User.builder()
                .email(request.email().toLowerCase().trim())
                .passwordHash(passwordEncoder.encode(request.password()))
                .userType(User.UserType.valueOf(request.userType()))
                .fullName(request.fullName().trim())
                .phoneNumber(request.phoneNumber())
                .cnic(request.cnic())
                .address(request.address())
                .build();

        return userRepository.save(user);
    }

    /** Tourist / HotelManager login. Admins must use the admin portal. */
    public LoginResponse login(String email, String rawPassword) {
        User user = checkCredentials(email, rawPassword, "Your account has been deactivated. Please contact support.");
        if (user.getUserType() == User.UserType.Admin) {
            throw ApiException.forbidden("Use the Admin portal to sign in.");
        }
        return issueToken(user);
    }

    /** Admin-only login. */
    public LoginResponse adminLogin(String email, String rawPassword) {
        User user = checkCredentials(email, rawPassword, "This account has been deactivated.");
        if (user.getUserType() != User.UserType.Admin) {
            throw ApiException.forbidden("Access denied. This portal is for administrators only.");
        }
        return issueToken(user);
    }

    public static UserSummary summaryOf(User u) {
        return new UserSummary(u.getUserId(), u.getEmail(), u.getFullName(), u.getUserType().name());
    }

    /** Same message for unknown email and wrong password (does not reveal which accounts exist). */
    private User checkCredentials(String email, String rawPassword, String deactivatedMessage) {
        User user = userRepository.findByEmail(email.toLowerCase())
                .orElseThrow(() -> ApiException.unauthorized("Invalid email or password."));
        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw ApiException.unauthorized("Invalid email or password.");
        }
        if (Boolean.FALSE.equals(user.getIsActive())) {
            throw ApiException.unauthorized(deactivatedMessage);
        }
        return user;
    }

    private LoginResponse issueToken(User user) {
        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);
        String token = jwtUtil.generateToken(user.getEmail(), user.getUserType().name());
        return new LoginResponse(token, summaryOf(user));
    }
}
