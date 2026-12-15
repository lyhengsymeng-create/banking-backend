package com.banking_backend.service.impl;

import com.banking_backend.entity.Account;
import com.banking_backend.entity.AccountStatus;
import com.banking_backend.entity.AccountType;
import com.banking_backend.entity.Customer;
import com.banking_backend.entity.Role;
import com.banking_backend.entity.User;
import com.banking_backend.repository.AccountRepository;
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

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AccountServiceSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private AccountRepository accountRepository;

    private User customerOneUser;
    private Customer customerOne;
    private Customer customerTwo;
    private Account customerOneAccount;
    private Account customerTwoAccount;

    @BeforeEach
    void setUp() {
        customerOneUser = createUser("account-customer-one", Role.CUSTOMER);
        User customerTwoUser = createUser("account-customer-two", Role.CUSTOMER);
        customerOne = createCustomer(customerOneUser, "Account", "One");
        customerTwo = createCustomer(customerTwoUser, "Account", "Two");
        customerOneAccount = createAccount(customerOne, "ACC-CUSTOMER-ONE");
        customerTwoAccount = createAccount(customerTwo, "ACC-CUSTOMER-TWO");
    }

    @Test
    void customerCanLookupOwnAccountByIdAndNumber() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/" + customerOneAccount.getId())
                        .with(authentication(authenticationFor(customerOneUser))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.customerId").value(customerOne.getId()))
                .andExpect(jsonPath("$.data.accountNumber")
                        .value(customerOneAccount.getAccountNumber()));

        mockMvc.perform(get("/api/v1/accounts/number/"
                        + customerOneAccount.getAccountNumber())
                        .with(authentication(authenticationFor(customerOneUser))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.customerId").value(customerOne.getId()));
    }

    @Test
    void customerCannotLookupAnotherCustomersAccounts() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/" + customerTwoAccount.getId())
                        .with(authentication(authenticationFor(customerOneUser))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/accounts/number/"
                        + customerTwoAccount.getAccountNumber())
                        .with(authentication(authenticationFor(customerOneUser))))
                .andExpect(status().isForbidden());

        assertThat(accountRepository.findById(customerTwoAccount.getId()))
                .isPresent();
    }

    @Test
    void customerAccountListingContainsOnlyOwnedAccounts() throws Exception {
        mockMvc.perform(get("/api/v1/accounts")
                        .with(authentication(authenticationFor(customerOneUser))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].customerId")
                        .value(customerOne.getId()))
                .andExpect(jsonPath("$.data.content[0].accountNumber")
                        .value(customerOneAccount.getAccountNumber()));
    }

    @Test
    void customerCannotOpenAccountForAnotherCustomer() throws Exception {
        long countBefore = accountRepository.count();

        mockMvc.perform(post("/api/v1/accounts")
                        .with(authentication(authenticationFor(customerOneUser)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accountJson(customerTwo.getId())))
                .andExpect(status().isForbidden());

        assertThat(accountRepository.count()).isEqualTo(countBefore);
        assertThat(accountRepository.findByCustomer_Id(customerTwo.getId()))
                .hasSize(1);
    }

    @Test
    void customerCanOpenAccountForOwnCustomerId() throws Exception {
        long countBefore = accountRepository.count();

        mockMvc.perform(post("/api/v1/accounts")
                        .with(authentication(authenticationFor(customerOneUser)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accountJson(customerOne.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.customerId").value(customerOne.getId()));

        assertThat(accountRepository.count()).isEqualTo(countBefore + 1);
        assertThat(accountRepository.findByCustomer_Id(customerOne.getId()))
                .hasSize(2);
    }

    @Test
    void customerCannotFreezeOrActivateAccounts() throws Exception {
        mockMvc.perform(patch("/api/v1/accounts/"
                        + customerOneAccount.getId() + "/freeze")
                        .with(authentication(authenticationFor(customerOneUser))))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/accounts/"
                        + customerOneAccount.getId() + "/activate")
                        .with(authentication(authenticationFor(customerOneUser))))
                .andExpect(status().isForbidden());

        assertThat(accountRepository.findById(customerOneAccount.getId())
                .orElseThrow().getStatus()).isEqualTo(AccountStatus.ACTIVE);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"ADMIN", "STAFF"})
    void adminAndStaffCanPerformOperationalAccountActions(Role role)
            throws Exception {
        User operator = createUser("account-operator-" + role.name(), role);
        long countBefore = accountRepository.count();

        mockMvc.perform(post("/api/v1/accounts")
                        .with(authentication(authenticationFor(operator)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accountJson(customerOne.getId())))
                .andExpect(status().isCreated());

        assertThat(accountRepository.count()).isEqualTo(countBefore + 1);

        mockMvc.perform(get("/api/v1/accounts")
                        .with(authentication(authenticationFor(operator))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(3));

        mockMvc.perform(patch("/api/v1/accounts/"
                        + customerOneAccount.getId() + "/freeze")
                        .with(authentication(authenticationFor(operator))))
                .andExpect(status().isOk());

        assertThat(accountRepository.findById(customerOneAccount.getId())
                .orElseThrow().getStatus()).isEqualTo(AccountStatus.FROZEN);

        mockMvc.perform(patch("/api/v1/accounts/"
                        + customerOneAccount.getId() + "/activate")
                        .with(authentication(authenticationFor(operator))))
                .andExpect(status().isOk());

        assertThat(accountRepository.findById(customerOneAccount.getId())
                .orElseThrow().getStatus()).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    void anonymousAccessIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/" + customerOneAccount.getId()))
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

    private Account createAccount(Customer customer, String accountNumber) {
        return accountRepository.save(Account.builder()
                .accountNumber(accountNumber)
                .accountType(AccountType.SAVINGS)
                .balance(BigDecimal.ZERO)
                .status(AccountStatus.ACTIVE)
                .customer(customer)
                .build());
    }

    private Authentication authenticationFor(User user) {
        CustomUserDetails userDetails = new CustomUserDetails(user);
        return new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities());
    }

    private String accountJson(Long customerId) {
        return """
                {
                    "customerId": %d,
                    "accountType": "SAVINGS"
                }
                """.formatted(customerId);
    }
}
