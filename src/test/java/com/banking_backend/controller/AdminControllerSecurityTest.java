
package com.banking_backend.controller;

import com.banking_backend.dto.request.CreateStaffRequest;
import com.banking_backend.dto.response.StaffResponse;
import com.banking_backend.service.AuthService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
class AdminControllerSecurityTest {

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private AuthService authService;

  private final String staffJson = """
      {
          "username": "staff01",
          "email": "staff01@example.com",
          "password": "staffpassword123"
      }
      """;

  @Test
  @DisplayName("STAFF must not create another STAFF")
  void staffMustNotCreateStaff() throws Exception {

    mockMvc.perform(post("/api/v1/admin/staff")
        .with(user("staff01").roles("STAFF"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(staffJson))
        .andExpect(status().isForbidden());

    verify(authService, never()).createStaff(any(CreateStaffRequest.class));
  }

  @Test
  @DisplayName("CUSTOMER must not create STAFF")
  void customerMustNotCreateStaff() throws Exception {

    mockMvc.perform(post("/api/v1/admin/staff")
        .with(user("customer01").roles("CUSTOMER"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(staffJson))
        .andExpect(status().isForbidden());

    verify(authService, never()).createStaff(any(CreateStaffRequest.class));
  }

  @Test
  @DisplayName("ADMIN can create STAFF")
  void adminCanCreateStaff() throws Exception {

    when(authService.createStaff(any(CreateStaffRequest.class)))
        .thenReturn(new StaffResponse(
            10L,
            "staff01",
            "staff01@example.com",
            "STAFF",
            true));

    mockMvc.perform(post("/api/v1/admin/staff")
        .with(user("admin01").roles("ADMIN"))
        .contentType(MediaType.APPLICATION_JSON)
        .content(staffJson))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.username").value("staff01"))
        .andExpect(jsonPath("$.data.role").value("STAFF"));

    verify(authService).createStaff(any(CreateStaffRequest.class));
  }

  @Test
  @DisplayName("Unauthenticated user must not create STAFF")
  void unauthenticatedMustNotCreateStaff() throws Exception {

    // Blocked = 401 or 403 (SecurityConfig defines no AuthenticationEntryPoint; Spring's default decides).
    ResultMatcher rejected = result -> assertThat(result.getResponse().getStatus()).isIn(401, 403);

    mockMvc.perform(post("/api/v1/admin/staff")
        .contentType(MediaType.APPLICATION_JSON)
        .content(staffJson))
        .andExpect(rejected);

    verify(authService, never()).createStaff(any(CreateStaffRequest.class));
  }
}
