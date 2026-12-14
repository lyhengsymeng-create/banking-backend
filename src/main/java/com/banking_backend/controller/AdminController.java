package com.banking_backend.controller;

import com.banking_backend.dto.request.CreateStaffRequest;
import com.banking_backend.dto.response.ApiResponse;
import com.banking_backend.dto.response.StaffResponse;
import com.banking_backend.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {

  private final AuthService authService;

  @PostMapping("/staff")
  public ResponseEntity<ApiResponse<StaffResponse>> createStaff(
      @Valid @RequestBody CreateStaffRequest request) {

    StaffResponse response = authService.createStaff(request);

    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResponse.success(
            "Staff account created successfully",
            response));
  }
}
