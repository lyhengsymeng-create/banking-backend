package com.banking_backend.service;

import com.banking_backend.dto.request.CreateStaffRequest;
import com.banking_backend.dto.request.LoginRequest;
import com.banking_backend.dto.request.RegisterRequest;
import com.banking_backend.dto.response.AuthResponse;
import com.banking_backend.dto.response.StaffResponse;

public interface AuthService {
    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    StaffResponse createStaff(CreateStaffRequest request);

}
