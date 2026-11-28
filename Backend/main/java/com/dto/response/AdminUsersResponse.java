package com.dto.response;

import java.util.List;

/** Response of GET /api/admin/users: all non-admin users plus summary counts. */
public record AdminUsersResponse(List<Row> users, int total, long tourists, long hotelManagers, long newThisMonth) {

    public record Row(Integer id, String fullName, String email, String userType, String phoneNumber,
                      boolean isActive, String createdAt) {}
}
