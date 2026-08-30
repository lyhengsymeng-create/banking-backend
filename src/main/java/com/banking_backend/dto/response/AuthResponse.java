package com.banking_backend.dto.response;

public record AuthResponse  (
    String token,
    String username,
    String role
){}
