package com.dto.request;

import jakarta.validation.constraints.*;

/**
 * Body of POST /api/auth/register (Tourist or HotelManager), validated with @Valid.
 * Bean-validation failures are answered by GlobalExceptionHandler with 422 + field errors.
 */
public record RegisterRequest(
        @NotBlank(message = "Full name is required.")
        @Size(min = 3, max = 255, message = "Full name must be between 3 and 255 characters.")
        @Pattern(regexp = "^[a-zA-Z\\s.\\-']+$", message = "Name cannot contain numbers or special characters.")
        String fullName,

        @NotBlank(message = "Email is required.")
        @Email(message = "Please provide a valid email address.")
        String email,

        @NotBlank(message = "Password is required.")
        @Size(min = 8, max = 128, message = "Password must be at least 8 characters.")
        String password,

        @NotBlank(message = "User type is required.")
        @Pattern(regexp = "Tourist|HotelManager", message = "User type must be Tourist or HotelManager.")
        String userType,

        @Pattern(regexp = "^03[0-9]{9}$|^$", message = "Phone number must be 11 digits starting with 03 (e.g. 03001234567).")
        String phoneNumber,

        @Pattern(regexp = "^\\d{5}-\\d{7}-\\d$|^$", message = "CNIC must be in format XXXXX-XXXXXXX-X.")
        String cnic,

        String address
) {}
