package com.banking_backend.controller;


import com.banking_backend.dto.request.LoginRequest;
import com.banking_backend.dto.request.RegisterRequest;
import com.banking_backend.dto.response.ApiResponse;
import com.banking_backend.dto.response.AuthResponse;
import com.banking_backend.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private  final AuthService authService;
    @PostMapping("/register")
    public ResponseEntity <ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request){
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(" Registration successful",response));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success("Login successful", response));
    }

}
