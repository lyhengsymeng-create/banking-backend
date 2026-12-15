package com.banking_backend.controller;

import com.banking_backend.service.CustomerService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Authorization tests for DELETE /api/v1/customers/{id} (ADMIN-only).
 *
 * Same infrastructure as AdminControllerSecurityTest: "test" profile (isolated test database,
 * never the development database) and a mocked service, so no customer data is read or written.
 */
@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
class CustomerControllerSecurityTest {

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private CustomerService customerService;

  /**
   * Blocked = 401 or 403. SecurityConfig currently defines no AuthenticationEntryPoint, so Spring
   * Security's default decides which of the two is returned for anonymous callers. Accepting both
   * keeps this test about "the request is rejected and nothing is deleted" rather than about that
   * default; tighten it to isUnauthorized() if a 401 entry point is added later.
   */
  private static ResultMatcher rejectedAsUnauthenticated() {
    return result -> assertThat(result.getResponse().getStatus()).isIn(401, 403);
  }

  @Test
  @DisplayName("ADMIN can delete a customer")
  void adminCanDeleteCustomer() throws Exception {

    mockMvc.perform(delete("/api/v1/customers/1")
        .with(user("admin01").roles("ADMIN")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Customer deleted"));

    verify(customerService).delete(1L);
  }

  @Test
  @DisplayName("CUSTOMER must not delete a customer")
  void customerMustNotDeleteCustomer() throws Exception {

    mockMvc.perform(delete("/api/v1/customers/1")
        .with(user("customer01").roles("CUSTOMER")))
        .andExpect(status().isForbidden());

    verify(customerService, never()).delete(any());
  }

  @Test
  @DisplayName("STAFF must not delete a customer")
  void staffMustNotDeleteCustomer() throws Exception {

    mockMvc.perform(delete("/api/v1/customers/1")
        .with(user("staff01").roles("STAFF")))
        .andExpect(status().isForbidden());

    verify(customerService, never()).delete(any());
  }

  @Test
  @DisplayName("Unauthenticated user must not delete a customer")
  void unauthenticatedMustNotDeleteCustomer() throws Exception {

    mockMvc.perform(delete("/api/v1/customers/1"))
        .andExpect(rejectedAsUnauthenticated());

    verify(customerService, never()).delete(any());
  }
}
