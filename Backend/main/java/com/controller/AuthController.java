package com.controller;

import com.dto.request.LoginRequest;
import com.dto.request.RegisterRequest;
import com.dto.response.LoginResponse;
import com.dto.response.RegisterResponse;
import com.exceptionhandling.ApiException;
import com.model.User;
import com.service.ActivityLogService;
import com.service.SettingsService;
import com.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * Authentication — presentation layer.
 * POST /api/auth/register     — Tourist / HotelManager sign-up
 * POST /api/auth/login        — Tourist / HotelManager login → JWT
 * POST /api/auth/admin/login  — Admin login → JWT
 */
@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private final UserService        userService;
    private final ActivityLogService logService;
    private final SettingsService    settingsService;

    public AuthController(UserService userService, ActivityLogService logService, SettingsService settingsService) {
        this.userService     = userService;
        this.logService      = logService;
        this.settingsService = settingsService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(@Valid @RequestBody RegisterRequest body, HttpServletRequest request) {
        // Feature gates (admin can switch registration off per user type)
        if ("Tourist".equals(body.userType()) && !settingsService.isEnabled("FEATURE_USER_REGISTRATION"))
            throw ApiException.unavailable("User registration is currently disabled.");
        if ("HotelManager".equals(body.userType()) && !settingsService.isEnabled("FEATURE_HM_REGISTRATION"))
            throw ApiException.unavailable("Hotel manager registration is currently disabled.");

        User created = userService.register(body);
        logService.log(created.getUserId(), "USER_REGISTER", request);
        return new RegisterResponse("Account created successfully.", UserService.summaryOf(created));
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest body, HttpServletRequest request) {
        LoginResponse result = userService.login(body.email(), body.password());
        logService.log(result.user().id(), "USER_LOGIN", request);
        return result;
    }

    @PostMapping("/admin/login")
    public LoginResponse adminLogin(@Valid @RequestBody LoginRequest body, HttpServletRequest request) {
        LoginResponse result = userService.adminLogin(body.email(), body.password());
        logService.log(result.user().id(), "ADMIN_LOGIN", request);
        return result;
    }
}
