package com.dto.request;

/** Body of DELETE /api/users/account — the password confirms the deletion. */
public record DeleteAccountRequest(String password) {}
