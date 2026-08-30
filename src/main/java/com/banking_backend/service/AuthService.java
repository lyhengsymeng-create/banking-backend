package com.banking_backend.service;


import com.banking_backend.dto.request.LoginRequest;
import com.banking_backend.dto.request.RegisterRequest;
import com.banking_backend.dto.response.AuthResponse;

public interface AuthService {
    AuthResponse register (RegisterRequest request);
    AuthResponse login (LoginRequest request);

}
