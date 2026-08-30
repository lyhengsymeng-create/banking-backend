package com.banking_backend.dto.response;

public record CustomerResponse (
        Long id,
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        String address
){}
