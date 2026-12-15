package com.banking_backend.service.impl;

import com.banking_backend.entity.Customer;
import com.banking_backend.entity.Role;
import com.banking_backend.entity.User;
import com.banking_backend.repository.CustomerRepository;
import com.banking_backend.repository.UserRepository;
import com.banking_backend.security.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CustomerServiceSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CustomerRepository customerRepository;

    private User customerOneUser;
    private User customerTwoUser;
    private Customer customerOne;
    private Customer customerTwo;

    @BeforeEach
    void setUp() {
        customerOneUser = createUser("customer-one", Role.CUSTOMER);
        customerTwoUser = createUser("customer-two", Role.CUSTOMER);
        customerOne = createCustomer(customerOneUser, "Customer", "One");
        customerTwo = createCustomer(customerTwoUser, "Customer", "Two");
    }

    @Test
    void customerCanRetrieveOwnProfile() throws Exception {
        mockMvc.perform(get("/api/v1/customers/" + customerOne.getId())
                        .with(authentication(authenticationFor(customerOneUser))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(customerOne.getId()))
                .andExpect(jsonPath("$.data.email").value(customerOne.getEmail()));
    }

    @Test
    void customerCannotRetrieveAnotherProfile() throws Exception {
        mockMvc.perform(get("/api/v1/customers/" + customerTwo.getId())
                        .with(authentication(authenticationFor(customerOneUser))))
                .andExpect(status().isForbidden());

        assertThat(customerRepository.findById(customerTwo.getId()))
                .isPresent();
    }

    @Test
    void customerCannotListAllProfiles() throws Exception {
        long countBefore = customerRepository.count();

        mockMvc.perform(get("/api/v1/customers")
                        .with(authentication(authenticationFor(customerOneUser))))
                .andExpect(status().isForbidden());

        assertThat(customerRepository.count()).isEqualTo(countBefore);
    }

    @Test
    void customerCanUpdateOwnProfile() throws Exception {
        mockMvc.perform(put("/api/v1/customers/" + customerOne.getId())
                        .with(authentication(authenticationFor(customerOneUser)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(customerJson(
                                "Updated",
                                "One",
                                customerOne.getEmail())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.firstName").value("Updated"))
                .andExpect(jsonPath("$.data.email").value(customerOne.getEmail()));

        assertThat(customerRepository.findById(customerOne.getId()).orElseThrow()
                .getFirstName()).isEqualTo("Updated");
    }

    @Test
    void customerCannotUpdateAnotherProfile() throws Exception {
        mockMvc.perform(put("/api/v1/customers/" + customerTwo.getId())
                        .with(authentication(authenticationFor(customerOneUser)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(customerJson(
                                "Changed",
                                "Two",
                                customerTwo.getEmail())))
                .andExpect(status().isForbidden());

        assertThat(customerRepository.findById(customerTwo.getId()).orElseThrow()
                .getFirstName()).isEqualTo("Customer");
    }

    @Test
    void customerCannotCreateArbitraryCustomer() throws Exception {
        long countBefore = customerRepository.count();

        mockMvc.perform(post("/api/v1/customers")
                        .with(authentication(authenticationFor(customerOneUser)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(customerJson(
                                "Arbitrary",
                                "Customer",
                                "arbitrary@example.com")))
                .andExpect(status().isForbidden());

        assertThat(customerRepository.count()).isEqualTo(countBefore);
        assertThat(customerRepository.findByEmail("arbitrary@example.com"))
                .isEmpty();
    }

    @Test
    void onlyAdminCanDeleteCustomer() throws Exception {
        User staff = createUser("staff", Role.STAFF);
        User admin = createUser("admin", Role.ADMIN);

        mockMvc.perform(delete("/api/v1/customers/" + customerOne.getId())
                        .with(authentication(authenticationFor(staff))))
                .andExpect(status().isForbidden());

        assertThat(customerRepository.existsById(customerOne.getId())).isTrue();

        mockMvc.perform(delete("/api/v1/customers/" + customerOne.getId())
                        .with(authentication(authenticationFor(admin))))
                .andExpect(status().isOk());

        assertThat(customerRepository.existsById(customerOne.getId())).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"ADMIN", "STAFF"})
    void adminAndStaffCanPerformOperationalCustomerOperations(Role role)
            throws Exception {
        User operator = createUser("operator-" + role.name(), role);

        mockMvc.perform(post("/api/v1/customers")
                        .with(authentication(authenticationFor(operator)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(customerJson(
                                "Operational",
                                role.name(),
                                "operational-" + role.name() + "@example.com")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/customers")
                        .with(authentication(authenticationFor(operator))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/customers/" + customerOne.getId())
                        .with(authentication(authenticationFor(operator)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(customerJson(
                                "Operated",
                                "One",
                                customerOne.getEmail())))
                .andExpect(status().isOk());

        assertThat(customerRepository.findById(customerOne.getId()).orElseThrow()
                .getFirstName()).isEqualTo("Operated");
    }

    @Test
    void anonymousAccessIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/customers/" + customerOne.getId()))
                .andExpect(result -> assertThat(
                        result.getResponse().getStatus()).isIn(401, 403));
    }

    private User createUser(String username, Role role) {
        return userRepository.save(User.builder()
                .username(username)
                .email(username + "@example.com")
                .password("password")
                .role(role)
                .enabled(true)
                .build());
    }

    private Customer createCustomer(User user, String firstName, String lastName) {
        return customerRepository.save(Customer.builder()
                .firstName(firstName)
                .lastName(lastName)
                .email(user.getEmail())
                .phoneNumber("012345678")
                .address("Test address")
                .user(user)
                .build());
    }

    private Authentication authenticationFor(User user) {
        CustomUserDetails userDetails = new CustomUserDetails(user);
        return new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities());
    }

    private String customerJson(String firstName, String lastName, String email) {
        return """
                {
                    "firstName": "%s",
                    "lastName": "%s",
                    "email": "%s",
                    "phoneNumber": "012345678",
                    "address": "Test address"
                }
                """.formatted(firstName, lastName, email);
    }
}
